package gravisuite.audio;

import cpw.mods.fml.client.FMLClientHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gravisuite.GraviSuite;
import gravisuite.audio.AudioManager;
import gravisuite.audio.AudioPosition;
import gravisuite.audio.AudioSource;
import gravisuite.audio.PositionSpec;
import java.lang.ref.Reference;
import java.lang.ref.ReferenceQueue;
import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.net.URL;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Queue;
import java.util.Vector;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.audio.SoundCategory;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.client.audio.SoundManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.sound.SoundLoadEvent;
import net.minecraftforge.common.MinecraftForge;
import paulscode.sound.SoundSystem;
import paulscode.sound.SoundSystemConfig;

@SideOnly(Side.CLIENT)
public class AudioManagerClient extends AudioManager {
   public float fadingDistance = 16.0F;
   private boolean enabled = true;
   private int maxSourceCount = 32;
   private final int streamingSourceCount = 4;
   private volatile SoundManager soundManager;
   private Field soundManagerLoaded;
   private volatile Thread initThread;
   private volatile SoundSystem soundSystem = null;
   private float masterVolume = 0.5F;
   public float defaultVolume = 1.2F;
   private int nextId = 0;
   private final ReferenceQueue<Object> objectReferenceQueue = new ReferenceQueue<Object>();
   private final Map<AudioManagerClient.WeakObject, List<AudioSource>> objectToAudioSourceMap = new HashMap<AudioManagerClient.WeakObject, List<AudioSource>>();

   public void initialize() {
      this.enabled = !GraviSuite.disableSounds;
      this.maxSourceCount = 32;
      if(this.maxSourceCount <= 6) {
         GraviSuite.addLog("Audio source limit too low to enable sounds.");
         this.enabled = false;
      }

      if(!this.enabled) {
         GraviSuite.addLog("Sounds disabled.");
      } else if(this.maxSourceCount < 6) {
         this.enabled = false;
      } else {
         GraviSuite.addLog("Using " + this.maxSourceCount + " audio sources.");
         SoundSystemConfig.setNumberStreamingChannels(4);
         SoundSystemConfig.setNumberNormalChannels(this.maxSourceCount - 4);
         int found = 0;

         for(Field field : SoundManager.class.getDeclaredFields()) {
            if(field.getType().isAssignableFrom(Boolean.TYPE)) {
               this.soundManagerLoaded = field;
               ++found;
            }
         }

         if(found != 1) {
            GraviSuite.addLog("Can\'t find SoundManager.loaded, audio disabled.");
            this.enabled = false;
         } else {
            this.soundManagerLoaded.setAccessible(true);
            MinecraftForge.EVENT_BUS.register(this);
         }
      }
   }

   @SubscribeEvent
   public void onSoundSetup(SoundLoadEvent event) {
      if(!this.enabled) {
         return;
      }

      Thread previousThread;
      synchronized(this) {
         previousThread = this.initThread;
         this.initThread = null;
         this.soundSystem = null;
         this.soundManager = null;
      }
      if(previousThread != null) {
         previousThread.interrupt();
      }

      this.objectToAudioSourceMap.clear();
      GraviSuite.addLog("Audio starting.");

      final SoundManager currentSoundManager;
      try {
         currentSoundManager = getSoundManager();
      } catch (RuntimeException exception) {
         GraviSuite.addLog("Audio unavailable: unable to access SoundManager: " + exception.getMessage());
         return;
      }
      if(currentSoundManager == null || this.soundManagerLoaded == null) {
         GraviSuite.addLog("Audio unavailable: SoundManager was not found.");
         return;
      }

      final Field loadedField = this.soundManagerLoaded;
      final AudioManagerClient manager = this;
      Thread thread = new Thread(new Runnable() {
         public void run() {
            try {
               while(!Thread.currentThread().isInterrupted()) {
                  if(!loadedField.getBoolean(currentSoundManager)) {
                     Thread.sleep(100L);
                     continue;
                  }

                  SoundSystem currentSoundSystem = AudioManagerClient.getSoundSystem(currentSoundManager);
                  synchronized(manager) {
                     if(manager.initThread != Thread.currentThread() || manager.soundManager != currentSoundManager) {
                        return;
                     }
                     if(currentSoundSystem == null) {
                        GraviSuite.addLog("Audio unavailable: SoundSystem was not found.");
                     } else {
                        manager.soundSystem = currentSoundSystem;
                        GraviSuite.addLog("Audio ready.");
                     }
                  }
                  return;
               }
            } catch (InterruptedException exception) {
               Thread.currentThread().interrupt();
            } catch (Exception exception) {
               synchronized(manager) {
                  if(manager.initThread == Thread.currentThread()) {
                     GraviSuite.addLog("Audio initialization failed: " + exception.getMessage());
                  }
               }
            } finally {
               synchronized(manager) {
                  if(manager.initThread == Thread.currentThread()) {
                     manager.initThread = null;
                  }
               }
            }
         }
      }, "GraviSuite audio init thread");
      thread.setDaemon(true);
      synchronized(this) {
         this.soundManager = currentSoundManager;
         this.initThread = thread;
      }
      thread.start();
   }

   private static SoundManager getSoundManager() {
      SoundHandler handler = Minecraft.getMinecraft().getSoundHandler();

      for(Field field : SoundHandler.class.getDeclaredFields()) {
         if(SoundManager.class.isAssignableFrom(field.getType())) {
            field.setAccessible(true);

            try {
               System.out.println("Found soundhandler");
               return (SoundManager)field.get(handler);
            } catch (Exception var6) {
               throw new RuntimeException(var6);
            }
         }
      }

      return null;
   }

   private static SoundSystem getSoundSystem(SoundManager soundManager) {
      for(Field field : SoundManager.class.getDeclaredFields()) {
         if(SoundSystem.class.isAssignableFrom(field.getType())) {
            field.setAccessible(true);

            try {
               System.out.println("Found soundsystem");
               return (SoundSystem)field.get(soundManager);
            } catch (Exception var6) {
               throw new RuntimeException(var6);
            }
         }
      }

      return null;
   }

   public void onTick() {
      if(this.enabled && this.valid()) {
         float configSoundVolume = Minecraft.getMinecraft().gameSettings.getSoundLevel(SoundCategory.MASTER);
         if(configSoundVolume != this.masterVolume) {
            this.masterVolume = configSoundVolume;
         }

         EntityPlayer player = Minecraft.getMinecraft().thePlayer;
         List<AudioManagerClient.WeakObject> audioSourceObjectsToRemove = new Vector<AudioManagerClient.WeakObject>();
         Reference<?> enqueuedReference;
         while((enqueuedReference = this.objectReferenceQueue.poll()) != null) {
            audioSourceObjectsToRemove.add((AudioManagerClient.WeakObject)enqueuedReference);
         }
         if(player == null) {
            audioSourceObjectsToRemove.addAll(this.objectToAudioSourceMap.keySet());
         } else {
            Queue<AudioSource> validAudioSources = new PriorityQueue<AudioSource>();

            for(Entry<AudioManagerClient.WeakObject, List<AudioSource>> entry : this.objectToAudioSourceMap.entrySet()) {
               if(entry.getKey().get() == null) {
                  audioSourceObjectsToRemove.add(entry.getKey());
               } else {
                  for(AudioSource audioSource : entry.getValue()) {
                     audioSource.updateVolume(player);
                     if(audioSource.getRealVolume() > 0.0F) {
                        validAudioSources.add(audioSource);
                     }
                  }
               }
            }

            for(int i = 0; !validAudioSources.isEmpty(); ++i) {
               if(i < this.maxSourceCount) {
                  validAudioSources.poll().activate();
               } else {
                  validAudioSources.poll().cull();
               }
            }
         }

         for(AudioManagerClient.WeakObject asToRemove : audioSourceObjectsToRemove) {
            this.removeSources(asToRemove);
         }

      }
   }

   public AudioSource createSource(Object obj, String initialSoundFile) {
      return this.createSource(obj, PositionSpec.Center, initialSoundFile, false, false, this.defaultVolume);
   }

   public AudioSource createSource(Object obj, PositionSpec positionSpec, String initialSoundFile, boolean loop, boolean priorized, float volume) {
      if(!this.enabled) {
         return null;
      } else if(!this.valid()) {
         return null;
      } else {
         String sourceName = getSourceName(this.nextId);
         ++this.nextId;
         AudioSource audioSource = new AudioSource(this.soundSystem, sourceName, obj, positionSpec, initialSoundFile, loop, priorized, volume);
         AudioManagerClient.WeakObject key = new AudioManagerClient.WeakObject(obj, this.objectReferenceQueue);
         if(!this.objectToAudioSourceMap.containsKey(key)) {
            this.objectToAudioSourceMap.put(key, new LinkedList<AudioSource>());
         }

         this.objectToAudioSourceMap.get(key).add(audioSource);
         return audioSource;
      }
   }

   public void removeSources(Object obj) {
      if(this.valid()) {
         AudioManagerClient.WeakObject key;
         if(obj instanceof AudioManagerClient.WeakObject) {
            key = (AudioManagerClient.WeakObject)obj;
         } else {
            key = new AudioManagerClient.WeakObject(obj, this.objectReferenceQueue);
         }

         if(this.objectToAudioSourceMap.containsKey(key)) {
            for(AudioSource audioSource : this.objectToAudioSourceMap.get(key)) {
               audioSource.remove();
            }

            this.objectToAudioSourceMap.remove(key);
         }
      }
   }

   public void playOnce(Object obj, String soundFile) {
      this.playOnce(obj, PositionSpec.Center, soundFile, false, this.defaultVolume);
   }

   public void playOnce(Object obj, PositionSpec positionSpec, String soundFile, boolean priorized, float volume) {
      if(this.enabled) {
         if(this.valid()) {
            System.out.println("Play once sound");
            AudioPosition position = AudioPosition.getFrom(obj, positionSpec);
            if(position != null) {
               URL url = AudioSource.class.getClassLoader().getResource("assets/gravisuite/sounds/" + soundFile);
               if(url == null) {
                  GraviSuite.addLog("Invalid sound file: " + soundFile);
               } else {
                  String sourceName = this.soundSystem.quickPlay(priorized, url, soundFile, false, position.x, position.y, position.z, 2, this.fadingDistance * Math.max(volume, 1.0F));
                  this.soundSystem.setVolume(sourceName, this.masterVolume * Math.min(volume, 1.0F));
               }
            }
         }
      }
   }

   public static void playSound(Object obj, PositionSpec positionSpec, String soundName) {
      ResourceLocation soundFile = new ResourceLocation("gravisuite", soundName);
      AudioPosition position = AudioPosition.getFrom(obj, positionSpec);
      FMLClientHandler.instance().getClient().getSoundHandler().playSound(new PositionedSoundRecord(soundFile, 1.0F, 1.0F, position.x, position.y, position.z));
   }

   public float getMasterVolume() {
      return this.masterVolume;
   }

   protected boolean valid() {
      try {
         return this.soundSystem != null && this.soundManager != null && this.soundManagerLoaded.getBoolean(this.soundManager);
      } catch (Exception var2) {
         throw new RuntimeException();
      }
   }

   private static String getSourceName(int id) {
      return "asm_snd" + id;
   }

   public static class WeakObject extends WeakReference<Object> {
      private final int hash;

      public WeakObject(Object obj) {
         super(obj);
         this.hash = System.identityHashCode(obj);
      }

      public WeakObject(Object obj, ReferenceQueue<Object> queue) {
         super(obj, queue);
         this.hash = System.identityHashCode(obj);
      }

      public boolean equals(Object object) {
         if(this == object) {
            return true;
         }
         if(!(object instanceof AudioManagerClient.WeakObject)) {
            return false;
         }

         Object referent = this.get();
         return referent != null && referent == ((AudioManagerClient.WeakObject)object).get();
      }

      public int hashCode() {
         return this.hash;
      }
   }
}

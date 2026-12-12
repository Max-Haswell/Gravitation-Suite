package gravisuite;

import cpw.mods.fml.common.Mod;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Checks GitHub for the latest stable GraviSuite release without blocking startup. */
public final class UpdateChecker {
   private static final String LATEST_RELEASE_API = "https://api.github.com/repos/Max-Haswell/Gravitation-Suite/releases/latest";
   private static final String RELEASES_PAGE = "https://github.com/Max-Haswell/Gravitation-Suite/releases";
   private static final int CONNECT_TIMEOUT_MILLIS = 5000;
   private static final int READ_TIMEOUT_MILLIS = 5000;
   private static final Pattern TAG_PATTERN = Pattern.compile("\"tag_name\"\\s*:\\s*\"([^\"]+)\"");
   private static final Pattern VERSION_PATTERN = Pattern.compile("(?:^|[-])v?(\\d+)\\.(\\d+)\\.(\\d+)$");

   private UpdateChecker() {
   }

   public static void checkForInstalledVersion() {
      if(GraviSuite.disableUpdateCheck) {
         return;
      }

      Mod modInfo = GraviSuite.class.getAnnotation(Mod.class);
      if(modInfo != null) {
         checkForUpdates(modInfo.version());
      }
   }

   public static void checkForUpdates(final String currentVersion) {
      if(parseVersion(currentVersion) == null) {
         GraviSuite.addLog("Skipping update check: unable to parse the installed version.");
         return;
      }

      Thread checker = new Thread(new Runnable() {
         public void run() {
            HttpURLConnection connection = null;
            try {
               connection = (HttpURLConnection)new URL(LATEST_RELEASE_API).openConnection();
               connection.setRequestMethod("GET");
               connection.setConnectTimeout(CONNECT_TIMEOUT_MILLIS);
               connection.setReadTimeout(READ_TIMEOUT_MILLIS);
               connection.setUseCaches(false);
               connection.setRequestProperty("Accept", "application/vnd.github+json");
               connection.setRequestProperty("User-Agent", "Gravitation-Suite/" + currentVersion);

               int responseCode = connection.getResponseCode();
               if(responseCode != HttpURLConnection.HTTP_OK) {
                  throw new IOException("GitHub returned HTTP " + responseCode);
               }

               String latestTag = readLatestTag(connection.getInputStream());
               int[] installed = parseVersion(currentVersion);
               int[] latest = parseVersion(latestTag);
               if(latest == null) {
                  throw new IOException("The latest GitHub release has an unsupported version tag.");
               }

               int comparison = compareVersions(latest, installed);
               if(comparison > 0) {
                  GraviSuite.addWarning("Доступна новая версия Gravitation Suite: " + formatVersion(latest) + " (у вас " + formatVersion(installed) + "). Скачать: " + RELEASES_PAGE);
               } else if(comparison == 0) {
                  GraviSuite.addLog("Проверка обновлений: установлена актуальная версия " + formatVersion(installed) + " (последний релиз " + formatVersion(latest) + ").");
               } else {
                  GraviSuite.addLog("Installed version " + currentVersion + " is newer than the latest published release " + latestTag + ".");
               }
            } catch (Exception exception) {
               GraviSuite.addLog("Update check failed: " + exception.getClass().getSimpleName() + ": " + exception.getMessage());
            } finally {
               if(connection != null) {
                  connection.disconnect();
               }
            }
         }
      }, "GraviSuite update checker");
      checker.setDaemon(true);
      checker.start();
   }

   private static String readLatestTag(InputStream input) throws IOException {
      BufferedReader reader = new BufferedReader(new InputStreamReader(input, "UTF-8"));
      StringBuilder response = new StringBuilder();
      try {
         String line;
         while((line = reader.readLine()) != null) {
            response.append(line);
            if(response.length() > 65536) {
               throw new IOException("GitHub release response was unexpectedly large.");
            }
         }
      } finally {
         reader.close();
      }

      Matcher matcher = TAG_PATTERN.matcher(response);
      if(!matcher.find()) {
         throw new IOException("GitHub release response did not contain a tag name.");
      }
      return matcher.group(1);
   }

   private static int[] parseVersion(String version) {
      if(version == null) {
         return null;
      }

      Matcher matcher = VERSION_PATTERN.matcher(version.trim());
      if(!matcher.find()) {
         return null;
      }

      try {
         return new int[]{Integer.parseInt(matcher.group(1)), Integer.parseInt(matcher.group(2)), Integer.parseInt(matcher.group(3))};
      } catch (NumberFormatException exception) {
         return null;
      }
   }

   private static String formatVersion(int[] version) {
      return "v" + version[0] + "." + version[1] + "." + version[2];
   }

   private static int compareVersions(int[] left, int[] right) {
      for(int i = 0; i < 3; ++i) {
         if(left[i] != right[i]) {
            return left[i] < right[i] ? -1 : 1;
         }
      }
      return 0;
   }
}

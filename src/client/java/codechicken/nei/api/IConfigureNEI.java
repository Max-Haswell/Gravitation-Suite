package codechicken.nei.api;

/** Compile-time signature for NEI's optional 1.7.10 config interface. Excluded from release jars. */
public interface IConfigureNEI {
   String getName();

   String getVersion();

   void loadConfig();
}

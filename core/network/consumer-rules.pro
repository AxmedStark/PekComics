# ============================================================================
# :core:network — consumer R8 rules
# ============================================================================

# Gson matches an answer by field name (total_pages, local_name ...). Renaming
# one of them makes Gson return an object with that field empty.
-keep class az.pekstudios.pekcomics.core.network.remote.** {
    <init>(...);
    <fields>;
    <methods>;
}

# The general rules for Retrofit and Gson are in :platform:network.

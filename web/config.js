// Public client configuration for MORPH website (safe to ship in browser).
// Row Level Security + private Storage bucket protect all data and APK access.
window.MORPH_CONFIG = {
  SUPABASE_URL: "https://bqreqdosxwfchemgsgjz.supabase.co",
  SUPABASE_PUBLISHABLE_KEY: "sb_publishable_QZJP_pxmxbku7kHf59Y7jA_LyOr3THH",
  STORAGE_BUCKET: "releases",
  APK_PATH: "Morphnotetaker.apk",
  APP_VERSION: "0.1.0",
  AUTH_REDIRECT_URL: window.location.origin + "/#download"
};

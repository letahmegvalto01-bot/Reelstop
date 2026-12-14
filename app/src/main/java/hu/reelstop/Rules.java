package hu.reelstop;

import java.util.HashSet;
import java.util.Set;

/** Tiszta Java: mit látunk a képernyőn, és szabad-e. Ha egy app frissül, itt kell igazítani. */
public final class Rules {
    public enum Screen { VIDEO, CHAT, FEED, OTHER }

    /** A képernyő kivonata. A labels kisbetűs feliratok. */
    public static final class Snapshot {
        public final Set<String> ids = new HashSet<>();     // view azonosítók, "pkg:id/" nélkül
        public final Set<String> labels = new HashSet<>();  // szövegek és leírások
        public final Set<String> topLabels = new HashSet<>(); // a képernyő felső 15%-án
        public final Set<String> selected = new HashSet<>(); // kiválasztott alsó fülek azonosítói
        public boolean searching = false;
        public int tabBarTop = 0, actionBarBottom = 0;
        public String url = "";
    }

    public static final String IG = "com.instagram.android";
    public static final String YT = "com.google.android.youtube";

    public static boolean isTikTok(String p) {
        return p.equals("com.zhiliaoapp.musically") || p.equals("com.ss.android.ugc.trill");
    }
    public static boolean isFacebook(String p) {
        return p.equals("com.facebook.katana") || p.equals("com.facebook.lite");
    }
    public static boolean isBrowser(String p) {
        return p.equals("com.android.chrome") || p.equals("com.sec.android.app.sbrowser");
    }
    public static boolean isWatched(String p) {
        return p.equals(IG) || p.equals(YT) || isTikTok(p) || isFacebook(p) || isBrowser(p);
    }
    /** Ahonnan megnyitott link "nekem küldött" videónak számít. */
    public static boolean isMessenger(String p) {
        switch (p) {
            case "com.facebook.orca": case "com.facebook.mlite": case "com.whatsapp":
            case "com.whatsapp.w4b": case "org.telegram.messenger": case "com.viber.voip":
            case "com.discord": case "com.snapchat.android": case "org.thoughtcrime.securesms":
            case "com.google.android.apps.messaging": case "com.samsung.android.messaging":
            case "com.google.android.gm":
                return true;
            default:
                return false;
        }
    }

    public static boolean isShortUrl(String url) {
        String u = url.toLowerCase().replaceFirst("^https?://", "").replaceFirst("^(www\\.|m\\.|vm\\.|vt\\.)", "");
        return u.startsWith("youtube.com/shorts") || u.startsWith("instagram.com/reel")
                || u.startsWith("facebook.com/reel") || u.startsWith("tiktok.com");
    }

    /** Az Instagram kezdőlapja és felfedező oldala el legyen-e takarva. */
    public static boolean hideFeed(String pkg, Snapshot s) {
        if (!pkg.equals(IG) || classify(pkg, s) != Screen.OTHER) return false;
        return s.selected.contains("feed_tab") || (s.selected.contains("search_tab") && !s.searching);
    }

    public static Screen classify(String pkg, Snapshot s) {
        if (pkg.equals(YT)) {
            return any(s.ids, "reel_recycler", "reel_player_page_container", "reel_watch_fragment_root")
                    ? Screen.VIDEO : Screen.OTHER;
        }
        if (pkg.equals(IG)) {
            if (any(s.ids, "clips_viewer_view_pager", "clips_viewer_container")) return Screen.VIDEO;
            return any(s.ids, "direct_thread_header", "row_thread_composer_edittext",
                    "inbox_refreshable_thread_list_recyclerview", "message_list") ? Screen.CHAT : Screen.OTHER;
        }
        if (isTikTok(pkg)) {
            // A főoldal fülei: ez mindig a végtelen feed.
            if (any(s.topLabels, "for you", "neked", "neked ajánlott")) return Screen.FEED;
            if (any(s.labels, "message...", "message…", "send a message...", "send a message…",
                    "üzenet...", "üzenet…", "üzenet küldése…", "üzenet küldése...",
                    "new followers", "új követők")) return Screen.CHAT;
            return contains(s.labels, "like video", "read or add comments", "videó kedvelése",
                    "hozzászólások olvasása") ? Screen.VIDEO : Screen.OTHER;
        }
        if (isFacebook(pkg)) {
            // Leggyengébb felismerés: a Facebook elrejti az azonosítóit.
            return any(s.topLabels, "reels") ? Screen.VIDEO : Screen.OTHER;
        }
        if (isBrowser(pkg)) {
            return isShortUrl(s.url) ? Screen.VIDEO : Screen.OTHER;
        }
        return Screen.OTHER;
    }

    private static boolean any(Set<String> set, String... keys) {
        for (String k : keys) if (set.contains(k)) return true;
        return false;
    }
    private static boolean contains(Set<String> set, String... parts) {
        for (String v : set) for (String p : parts) if (v.contains(p)) return true;
        return false;
    }
}

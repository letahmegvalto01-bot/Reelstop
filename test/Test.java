import hu.reelstop.Gate;
import hu.reelstop.Rules;
import hu.reelstop.Rules.Screen;

public class Test {
    static int n = 0;
    static void check(boolean ok, String name) { n++; if (!ok) throw new AssertionError(name); }
    public static void main(String[] a) {
        String IG = Rules.IG, YT = Rules.YT, WA = "com.whatsapp", HOME = "launcher";
        Gate g = new Gate();
        g.onForeground(IG, 0);
        check(g.onScreen(IG, Screen.VIDEO, "", 100), "reels fül tiltva");

        g = new Gate(); g.onForeground(IG, 0);
        g.onScreen(IG, Screen.CHAT, "", 0);
        check(!g.onScreen(IG, Screen.VIDEO, "", 60000), "chatből nyitott szabad, hosszú várakozás után is");
        check(!g.onPagerScroll(0, 0, 60200), "betöltés");
        check(g.onPagerScroll(1, 900, 63000), "továbbgörgetés tiltva");
        g.onScreen(IG, Screen.CHAT, "", 64000);
        check(!g.onScreen(IG, Screen.VIDEO, "", 66000), "második küldött videó");

        g = new Gate(); g.onForeground(IG, 0);
        g.onScreen(IG, Screen.CHAT, "", 0);
        g.onScreen(IG, Screen.OTHER, "", 1000);
        check(g.onScreen(IG, Screen.VIDEO, "", 9000), "chat után máshonnan tiltva");

        g = new Gate(); g.onForeground(WA, 0); g.onForeground(YT, 1000);
        check(!g.onScreen(YT, Screen.VIDEO, "", 2000), "WhatsApp link szabad");
        g = new Gate(); g.onForeground(WA, 0); g.onForeground(HOME, 500); g.onForeground(YT, 1000);
        check(g.onScreen(YT, Screen.VIDEO, "", 2000), "kezdőképernyőről tiltva");

        String chrome = "com.android.chrome";
        g = new Gate(); g.onForeground(WA, 0); g.onForeground(chrome, 1000);
        check(!g.onScreen(chrome, Screen.VIDEO, "youtube.com/shorts/a", 2000), "böngésző link szabad");
        check(g.onScreen(chrome, Screen.VIDEO, "youtube.com/shorts/b", 9000), "böngészőben következő tiltva");

        check(Rules.isShortUrl("https://www.youtube.com/shorts/x"), "url");
        check(Rules.isShortUrl("vm.tiktok.com/abc"), "tiktok url");
        check(!Rules.isShortUrl("youtube.com/watch?v=x"), "sima videó");

        Rules.Snapshot s = new Rules.Snapshot(); s.topLabels.add("neked"); s.labels.add("neked");
        check(Rules.classify("com.zhiliaoapp.musically", s) == Screen.FEED, "tiktok feed");
        s = new Rules.Snapshot(); s.ids.add("reel_recycler");
        check(Rules.classify(YT, s) == Screen.VIDEO, "shorts");
        s = new Rules.Snapshot(); s.selected.add("feed_tab");
        check(Rules.hideFeed(IG, s), "feed takarva");
        check(!Rules.hideFeed(YT, s), "csak instagram");
        s.ids.add("direct_thread_header");
        check(!Rules.hideFeed(IG, s), "chat nincs takarva");
        System.out.println("OK " + n);
    }
}

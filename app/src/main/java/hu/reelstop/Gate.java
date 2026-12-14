package hu.reelstop;

/** Állapotgép: egy küldött videó megnézhető, a továbbgörgetés nem. Idők ezredmásodpercben. */
public final class Gate {
    private static final long CHAT_GRACE = 2500, LINK_GRACE = 10000, CLOSE_DELAY = 1000, SETTLE = 1500;

    private String foreground = "";
    private String chatApp = "", videoApp = "";
    private long chatLeftAt = 0;      // 0 = még a chatben vagyunk
    private long linkUntil = 0;
    private long openedAt = 0, goneAt = 0;
    private boolean open = false, allowed = false;
    private int firstIndex = -1;
    private String firstUrl = "";

    public void onForeground(String pkg, long now) {
        if (pkg.equals(foreground)) return;
        linkUntil = Rules.isMessenger(foreground) && Rules.isWatched(pkg) ? now + LINK_GRACE
                : (Rules.isWatched(foreground) && Rules.isWatched(pkg) ? linkUntil : 0);
        foreground = pkg;
        if (!pkg.equals(videoApp)) open = false;
    }

    /** @return true, ha ezt a képernyőt le kell tiltani. */
    public boolean onScreen(String pkg, Rules.Screen screen, String url, long now) {
        if (screen != Rules.Screen.VIDEO) {
            if (screen == Rules.Screen.CHAT) {
                chatApp = pkg;
                chatLeftAt = 0;
            } else if (chatLeftAt == 0) {
                chatLeftAt = now;
            }
            if (open) {
                if (goneAt == 0) goneAt = now;
                if (screen == Rules.Screen.CHAT || now - goneAt >= CLOSE_DELAY) open = false;
            }
            return screen == Rules.Screen.FEED;
        }
        goneAt = 0;
        if (!open || !pkg.equals(videoApp)) {
            open = true;
            videoApp = pkg;
            openedAt = now;
            firstIndex = -1;
            firstUrl = url;
            boolean fromChat = pkg.equals(chatApp) && (chatLeftAt == 0 || now - chatLeftAt <= CHAT_GRACE);
            allowed = fromChat || now <= linkUntil;
            linkUntil = 0;
            chatApp = "";
        }
        // Böngészőben nincs megbízható görgetés-esemény: a megváltozott cím jelzi a következő videót.
        if (allowed && !url.equals(firstUrl)) {
            if (now - openedAt < 4000) firstUrl = url; else allowed = false;
        }
        return !allowed;
    }

    /** Teljes képernyős lapozó görgetése. index = -1, ha ismeretlen. */
    public boolean onPagerScroll(int index, int deltaY, long now) {
        if (!open) return false;
        if (index >= 0 && firstIndex < 0) firstIndex = index;
        if (now - openedAt < SETTLE) return false;
        if (deltaY != 0 || (index >= 0 && index != firstIndex)) allowed = false;
        return !allowed;
    }
}

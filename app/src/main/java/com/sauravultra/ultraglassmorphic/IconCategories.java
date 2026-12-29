package com.sauravultra.ultraglassmorphic;

import android.content.Context;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Sorts the icons into groups for the Icons page, from the app each icon is for (appfilter.xml) and its name. */
final class IconCategories {

    private IconCategories() {
    }

    private static final String[] GOOGLE = {"com.google.", "com.android.chrome", "com.android.vending", "gmail", "youtube"};
    private static final String[] MICROSOFT = {"com.microsoft.", "com.skype", "com.linkedin", "outlook", "teams", "onedrive"};
    private static final String[] SOCIAL = {"whatsapp", "instagram", "facebook", "telegram", "snapchat", "twitter", "reddit", "discord",
            "linkedin", "signal", "threads", "messenger", "sharechat", "pinterest", "tumblr", "truecaller", "exteragram", "tinder",
            "bumble", "quora", "mastodon", "bluesky", "viber", "wechat", "line.android", "kakao", "jio.chat", "moj", "josh"};
    private static final String[] MONEY = {"bank", "pay", "upi", "phonepe", "paytm", "bhim", "paisa", "zerodha", "kite", "groww", "upstox",
            "sbi", "hdfc", "icici", "axis", "kotak", "cred", "mobikwik", "angel", "coin", "wallet", "money", "finance", "trade", "crypto",
            "binance", "wazirx", "aadhaar", "digilocker", "umang", "loan", "insurance", "mutual"};
    private static final String[] SHOP = {"amazon.mshop", "shop", "flipkart", "myntra", "meesho", "ajio", "nykaa", "swiggy", "zomato",
            "blinkit", "zepto", "bigbasket", "jiomart", "snapdeal", "tatacliq", "dominos", "ubereats", "dunzo", "instamart", "lenskart",
            "purplle", "firstcry", "decathlon", "ikea", "food", "grocer", "uber", "olacabs", "rapido", "irctc", "makemytrip", "goibibo", "redbus"};
    private static final String[] MEDIA = {"spotify", "music", "video", "player", "netflix", "avod", "hotstar", "jiocinema", "mxtech",
            "vlc", "gaana", "wynk", "saavn", "sonyliv", "zee5", "audible", "podcast", "soundcloud", "shazam", "tidal", "deezer",
            "twitch", "plex", "kodi", "mxplayer", "jiotv", "prime", "crunchyroll", "voot", "radio"};
    private static final String[] GAMES = {"game", "supercell", "com.king.", "rovio", "miniclip", "activision", "tencent.ig", "pubg", "krafton",
            "garena", "freefire", "mojang", "minecraft", "roblox", "com.ea.", "gameloft", "innersloth", "kiloo", "imangi", "halfbrick",
            "zynga", "playrix", "moonactive", "niantic", "chess", "ludo", "sudoku", "puzzle", "candy", "clash", "subway", "temple",
            "8ball", "carrom", "bgmi", "callofduty", "asphalt", "moonton", "hoyoverse", "mihoyo", "netease", "outfit7", "voodoo", "sybo",
            "ketchapp", "dreamgames", "among", "angry", "fortnite", "genshin", "brawl", "royale", "dream11", "winzo"};
    private static final String[] SYSTEM = {"com.android.", "com.oneplus", "com.oplus", "com.coloros", "com.heytap", "com.samsung",
            "com.sec.", "com.miui", "com.xiaomi", "com.nothing", "com.realme", "com.vivo", "com.huawei", "com.motorola", "com.asus",
            "settings", "camera", "dialer", "contacts", "calculator", "calendar", "clock", "gallery", "files", "filemanager", "notes",
            "recorder", "weather", "compass", "launcher", "keyboard", "gboard", "browser"};

    static LinkedHashMap<String, List<String>> make(Context c, String[] names, String[] newest) {
        Set<String> all = new HashSet<>();
        for (String n : names) {
            all.add(n);
        }
        Set<String> duo = new HashSet<>();            // the Glass Shapes set is listed among the newest icons
        for (String n : newest) {
            if (n.startsWith("duo_")) {
                duo.add(n);
            }
        }
        Map<String, List<String>> pkgs = new HashMap<>();
        try (android.content.res.XmlResourceParser x = c.getResources().getXml(R.xml.appfilter)) {
            for (int ev = x.getEventType(); ev != org.xmlpull.v1.XmlPullParser.END_DOCUMENT; ev = x.next()) {
                if (ev != org.xmlpull.v1.XmlPullParser.START_TAG || !"item".equals(x.getName())) {
                    continue;
                }
                String comp = x.getAttributeValue(null, "component"), draw = x.getAttributeValue(null, "drawable");
                if (comp == null || draw == null || !comp.startsWith("ComponentInfo{")) {
                    continue;
                }
                int slash = comp.indexOf('/');
                String pkg = comp.substring(14, slash > 14 ? slash : comp.length() - 1).toLowerCase(Locale.ROOT);
                String base = draw.replaceAll("_v\\d+$", "");
                List<String> l = pkgs.get(base);
                if (l == null) {
                    l = new ArrayList<>();
                    pkgs.put(base, l);
                }
                l.add(pkg);
            }
        } catch (Exception ignored) {
            // the names still sort the icons
        }

        LinkedHashMap<String, List<String>> out = new LinkedHashMap<>();
        List<String> latest = new ArrayList<>();
        for (String n : newest) {
            if (c.getResources().getIdentifier(n, "drawable", c.getPackageName()) != 0) {
                latest.add(n);
            }
        }
        out.put("Latest", latest);
        List<String> everything = new ArrayList<>();
        for (String n : names) {
            everything.add(n);
        }
        out.put("All", everything);
        String[] titles = {"Glass Shapes", "Google", "Microsoft", "Social and chat", "Money and pay", "Shopping, food and travel",
                "Music and video", "Games", "Phone and tools", "Alternates"};
        for (String t : titles) {
            out.put(t, new ArrayList<>());
        }
        out.put("Other apps", new ArrayList<>());
        for (String n : names) {
            if (duo.contains(n)) {
                out.get("Glass Shapes").add(n);
                continue;
            }
            boolean alt = n.matches(".*_alt\\d*$");
            String parent = n.replaceAll("_alt\\d*$", "");
            StringBuilder hay = new StringBuilder(n.toLowerCase(Locale.ROOT));
            for (String key : new String[]{n, parent}) {
                List<String> l = pkgs.get(key);
                if (l != null) {
                    for (String p : l) {
                        hay.append(' ').append(p);
                    }
                }
            }
            String h = hay.toString();
            boolean placed = false;
            if (has(h, GOOGLE)) {
                out.get("Google").add(n);
                placed = true;
            }
            if (has(h, MICROSOFT)) {
                out.get("Microsoft").add(n);
                placed = true;
            }
            if (has(h, GAMES)) {
                out.get("Games").add(n);
                placed = true;
            } else if (has(h, SOCIAL)) {
                out.get("Social and chat").add(n);
                placed = true;
            } else if (has(h, MONEY)) {
                out.get("Money and pay").add(n);
                placed = true;
            } else if (has(h, MEDIA)) {
                out.get("Music and video").add(n);
                placed = true;
            } else if (has(h, SHOP)) {
                out.get("Shopping, food and travel").add(n);
                placed = true;
            } else if (has(h, SYSTEM)) {
                out.get("Phone and tools").add(n);
                placed = true;
            }
            if (alt) {
                out.get("Alternates").add(n);
            } else if (!placed) {
                out.get("Other apps").add(n);
            }
        }
        return out;
    }

    private static boolean has(String hay, String[] keys) {
        for (String k : keys) {
            if (hay.contains(k)) {
                return true;
            }
        }
        return false;
    }
}

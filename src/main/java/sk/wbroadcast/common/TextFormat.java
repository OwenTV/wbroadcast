package sk.wbroadcast.common;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Platform independent text formatting shared by the Paper and Velocity versions.
 * Converts &amp; codes, &amp;#RRGGBB and {#RRGGBB>}gradients{#RRGGBB<} into MiniMessage.
 */
public final class TextFormat {

    private TextFormat() {
    }

    private static final Pattern HEX = Pattern.compile("&#([0-9a-fA-F]{6})");
    // Gradient: {#RRGGBB>}text{#RRGGBB<}  with optional middle stops {#RRGGBB<>}
    // (matched after escaping, where every "<" has become "\<")
    private static final Pattern GRADIENT = Pattern.compile("\\{#([0-9a-fA-F]{6})>}(.*?)\\{#([0-9a-fA-F]{6})\\\\<}");
    private static final Pattern GRADIENT_STOP = Pattern.compile("\\{#([0-9a-fA-F]{6})\\\\<>}");
    private static final Pattern COLOR_ONLY = Pattern.compile("&#[0-9a-fA-F]{6}|&[0-9a-fA-F]");
    private static final Pattern CODE = Pattern.compile("&([0-9a-fk-orA-FK-OR])");
    private static final Map<Character, String> CODES = new HashMap<>();

    static {
        String[] colors = {"black", "dark_blue", "dark_green", "dark_aqua", "dark_red", "dark_purple", "gold",
                "gray", "dark_gray", "blue", "green", "aqua", "red", "light_purple", "yellow", "white"};
        String keys = "0123456789abcdef";
        for (int i = 0; i < keys.length(); i++) CODES.put(keys.charAt(i), "<reset><" + colors[i] + ">");
        CODES.put('k', "<obfuscated>");
        CODES.put('l', "<bold>");
        CODES.put('m', "<strikethrough>");
        CODES.put('n', "<underlined>");
        CODES.put('o', "<italic>");
        CODES.put('r', "<reset>");
    }

    /** Converts &amp; colour codes, &amp;#RRGGBB and gradients into the server's rich text format. */
    public static String colorize(String text) {
        // Placeholders from other plugins may return § codes - treat them like & codes
        text = text.replace('§', '&');
        // Escape so that only & codes are interpreted; "<" and "\" stay literal text
        text = text.replace("\\", "\\\\").replace("<", "\\<");
        text = applyGradients(text);
        text = HEX.matcher(text).replaceAll("<reset><#$1>");
        Matcher m = CODE.matcher(text);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            char code = Character.toLowerCase(m.group(1).charAt(0));
            m.appendReplacement(sb, Matcher.quoteReplacement(CODES.get(code)));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    /** Turns {#AAAAAA>}text{#BBBBBB<} (with optional {#CCCCCC<>} stops) into a colour gradient. */
    private static String applyGradients(String text) {
        Matcher m = GRADIENT.matcher(text);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            List<String> stops = new ArrayList<>();
            stops.add("#" + m.group(1));
            Matcher mid = GRADIENT_STOP.matcher(m.group(2));
            StringBuilder inner = new StringBuilder();
            while (mid.find()) {
                stops.add("#" + mid.group(1));
                mid.appendReplacement(inner, "");
            }
            mid.appendTail(inner);
            stops.add("#" + m.group(3));
            // Colour codes inside a gradient would break it - keep only formatting (&l, &o, ...)
            String content = COLOR_ONLY.matcher(inner.toString()).replaceAll("");
            String replacement = "<reset><gradient:" + String.join(":", stops) + ">" + content + "</gradient>";
            m.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        m.appendTail(sb);
        return sb.toString();
    }

}

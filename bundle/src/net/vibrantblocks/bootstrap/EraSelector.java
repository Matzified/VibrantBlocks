package net.vibrantblocks.bootstrap;

/**
 * Maps the running Minecraft version to the matching compiled era package.
 */
public final class EraSelector {
    private EraSelector() {
    }

    public static String select(String mcVersion) {
        if (mcVersion == null) {
            return null;
        }
        return switch (mcVersion) {
            case "1.21", "1.21.1" -> "v1_21_0";
            case "1.21.2", "1.21.3", "1.21.4" -> "v1_21_2";
            case "1.21.5" -> "v1_21_5";
            case "1.21.6", "1.21.7", "1.21.8" -> "v1_21_6";
            case "1.21.9", "1.21.10" -> "v1_21_9";
            case "1.21.11" -> "v1_21_11";
            case "26.1", "26.1.1", "26.1.2" -> "v26_1";
            case "26.2" -> "v26_2";
            case "26.3" -> "v26_3";
            case "26.4" -> "v26_4";
            default -> {
                if (mcVersion.startsWith("1.21.11")) {
                    yield "v1_21_11";
                }
                if (mcVersion.startsWith("1.21.9") || mcVersion.startsWith("1.21.10")) {
                    yield "v1_21_9";
                }
                if (mcVersion.startsWith("1.21.6") || mcVersion.startsWith("1.21.7") || mcVersion.startsWith("1.21.8")) {
                    yield "v1_21_6";
                }
                if (mcVersion.startsWith("1.21.5")) {
                    yield "v1_21_5";
                }
                if (mcVersion.startsWith("1.21.2") || mcVersion.startsWith("1.21.3") || mcVersion.startsWith("1.21.4")) {
                    yield "v1_21_2";
                }
                if (mcVersion.startsWith("1.21")) {
                    yield "v1_21_0";
                }
                if (mcVersion.startsWith("26.4")) {
                    yield "v26_4";
                }
                if (mcVersion.startsWith("26.3")) {
                    yield "v26_3";
                }
                if (mcVersion.startsWith("26.2")) {
                    yield "v26_2";
                }
                if (mcVersion.startsWith("26.1")) {
                    yield "v26_1";
                }
                yield null;
            }
        };
    }
}

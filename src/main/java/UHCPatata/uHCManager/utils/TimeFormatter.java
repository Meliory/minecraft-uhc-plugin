package UHCPatata.uHCManager.utils;

public class TimeFormatter {

    public static String formatMillis(long millis) {
        long seconds = millis / 1000;
        return formatSeconds(seconds);
    }

    public static String formatSeconds(long totalSeconds) {
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;

        if (hours > 0) {
            return String.format("%02d:%02d:%02d", hours, minutes, seconds);
        } else {
            return String.format("%02d:%02d", minutes, seconds);
        }
    }

    public static String formatSecondsVerbose(long totalSeconds) {
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;

        StringBuilder sb = new StringBuilder();

        if (hours > 0) {
            sb.append(hours).append("h ");
        }
        if (minutes > 0) {
            sb.append(minutes).append("m ");
        }
        if (seconds > 0 || sb.length() == 0) {
            sb.append(seconds).append("s");
        }

        return sb.toString().trim();
    }

    public static long parseTimeString(String timeStr) {
        timeStr = timeStr.toLowerCase().trim();
        long totalSeconds = 0;

        try {
            if (timeStr.endsWith("h")) {
                totalSeconds = Long.parseLong(timeStr.substring(0, timeStr.length() - 1)) * 3600;
            } else if (timeStr.endsWith("m")) {
                totalSeconds = Long.parseLong(timeStr.substring(0, timeStr.length() - 1)) * 60;
            } else if (timeStr.endsWith("s")) {
                totalSeconds = Long.parseLong(timeStr.substring(0, timeStr.length() - 1));
            } else {
                totalSeconds = Long.parseLong(timeStr);
            }
        } catch (NumberFormatException e) {
            return -1;
        }

        return totalSeconds;
    }
}

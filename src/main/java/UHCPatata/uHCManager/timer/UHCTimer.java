package UHCPatata.uHCManager.timer;

import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;

public class UHCTimer {
    private final Plugin plugin;
    private TimerState state;
    private long startTimeMillis;
    private long pausedAtMillis;
    private long totalPausedMillis;
    private long durationMillis;
    private BukkitRunnable timerTask;

    public UHCTimer(Plugin plugin, long durationMillis) {
        this.plugin = plugin;
        this.durationMillis = durationMillis;
        this.state = TimerState.IDLE;
        this.totalPausedMillis = 0;
    }

    public void start() {
        if (state != TimerState.IDLE && state != TimerState.FINISHED) {
            plugin.getLogger().warning("[UHC Timer] Cannot start timer from state: " + state);
            return;
        }

        this.state = TimerState.RUNNING;
        this.startTimeMillis = System.currentTimeMillis();
        this.totalPausedMillis = 0;
        plugin.getLogger().info("[UHC Timer] Timer started with duration: " + (durationMillis / 1000) + " seconds");

        startInternalTimer();
    }

    public void pause() {
        if (state != TimerState.RUNNING) {
            plugin.getLogger().warning("[UHC Timer] Cannot pause timer from state: " + state);
            return;
        }

        this.state = TimerState.PAUSED;
        this.pausedAtMillis = System.currentTimeMillis();
        plugin.getLogger().info("[UHC Timer] Timer paused at: " + getElapsedMillis() + "ms");

        if (timerTask != null) {
            timerTask.cancel();
        }
    }

    public void resume() {
        if (state != TimerState.PAUSED) {
            plugin.getLogger().warning("[UHC Timer] Cannot resume timer from state: " + state);
            return;
        }

        long pauseDuration = System.currentTimeMillis() - pausedAtMillis;
        this.totalPausedMillis += pauseDuration;
        this.state = TimerState.RUNNING;
        plugin.getLogger().info("[UHC Timer] Timer resumed after pause of: " + pauseDuration + "ms");

        startInternalTimer();
    }

    public void stop() {
        this.state = TimerState.FINISHED;
        plugin.getLogger().info("[UHC Timer] Timer stopped");

        if (timerTask != null) {
            timerTask.cancel();
            timerTask = null;
        }
    }

    public void reset() {
        stop();
        this.state = TimerState.IDLE;
        this.startTimeMillis = 0;
        this.pausedAtMillis = 0;
        this.totalPausedMillis = 0;
        plugin.getLogger().info("[UHC Timer] Timer reset");
    }

    public void setTime(long millis) {
        if (state == TimerState.IDLE) {
            plugin.getLogger().warning("[UHC Timer] Cannot set time when timer is IDLE. Start the timer first.");
            return;
        }

        if (state == TimerState.FINISHED) {
            plugin.getLogger().warning("[UHC Timer] Cannot set time when timer is FINISHED.");
            return;
        }

        long currentElapsed = getElapsedMillis();
        long adjustment = millis - currentElapsed;

        if (state == TimerState.PAUSED) {
            this.startTimeMillis -= adjustment;
            this.pausedAtMillis -= adjustment;
        } else {
            this.startTimeMillis -= adjustment;
        }

        plugin.getLogger().info("[UHC Timer] Time adjusted by: " + adjustment + "ms (new elapsed: " + millis + "ms)");
    }

    public long getElapsedMillis() {
        if (state == TimerState.IDLE) {
            return 0;
        }

        if (state == TimerState.PAUSED) {
            return pausedAtMillis - startTimeMillis - totalPausedMillis;
        }

        return System.currentTimeMillis() - startTimeMillis - totalPausedMillis;
    }

    public long getRemainingMillis() {
        return Math.max(0, durationMillis - getElapsedMillis());
    }

    public boolean isFinished() {
        return state == TimerState.FINISHED || getRemainingMillis() == 0;
    }

    public TimerState getState() {
        return state;
    }

    public void setDuration(long durationMillis) {
        this.durationMillis = durationMillis;
        plugin.getLogger().info("[UHC Timer] Duration set to: " + (durationMillis / 1000) + " seconds");
    }

    public long getDurationMillis() {
        return durationMillis;
    }

    private void startInternalTimer() {
        timerTask = new BukkitRunnable() {
            @Override
            public void run() {
                if (state != TimerState.RUNNING) {
                    cancel();
                    return;
                }

                if (getRemainingMillis() == 0) {
                    state = TimerState.FINISHED;
                    plugin.getLogger().info("[UHC Timer] Timer finished");
                    cancel();
                }
            }
        };

        timerTask.runTaskTimer(plugin, 0L, 1L);
    }
}

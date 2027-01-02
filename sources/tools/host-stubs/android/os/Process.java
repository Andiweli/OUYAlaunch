package android.os;
/** Host test double: no attempt to simulate Android scheduling priorities. */
public final class Process {
    public static final int THREAD_PRIORITY_BACKGROUND = 10;
    public static final int THREAD_PRIORITY_DEFAULT = 0;
    public static final int THREAD_PRIORITY_LESS_FAVORABLE = 1;
    public static void setThreadPriority(int priority) {}
}

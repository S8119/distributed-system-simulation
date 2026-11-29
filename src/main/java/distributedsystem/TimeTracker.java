package distributedsystem;

public class TimeTracker
{
    long totalTime;

    public TimeTracker()
    {
        this.totalTime = 0;
    }

    public void addTime(long time)
    {
        this.totalTime += time;
    }

    public void subtractTime(long time)
    {
        this.totalTime -= time;
    }

    public long getTotalTime()
    {
        return this.totalTime;
    }
}

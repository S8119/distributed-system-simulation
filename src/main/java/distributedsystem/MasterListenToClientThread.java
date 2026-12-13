package distributedsystem;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.HashMap;

public class MasterListenToClientThread extends Thread
{
    private static int nextJobId = 1;

    private static synchronized int getNextJobId()
    {
        return nextJobId++;
    }

    private Socket clientSocket;
    private PrintWriter slaveAwriter;
    private PrintWriter slaveBwriter;
    private HashMap<String, Job> inProgressJobs;
    private TimeTracker timeLeftSlaveA;
    private TimeTracker timeLeftSlaveB;
    private String id;

    public MasterListenToClientThread(
            Socket clientSocket, PrintWriter slaveAwriter, PrintWriter slaveBwriter,
            HashMap<String, Job> inProgressJobs,
            TimeTracker timeLeftSlaveA, TimeTracker timeLeftSlaveB, String id)
    {
        this.clientSocket = clientSocket;
        this.slaveAwriter = slaveAwriter;
        this.slaveBwriter = slaveBwriter;
        this.inProgressJobs = inProgressJobs;
        this.timeLeftSlaveA = timeLeftSlaveA;
        this.timeLeftSlaveB = timeLeftSlaveB;
        this.id = id;
    }

    public void run()
    {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(clientSocket.getInputStream())))
        {
            String clientMessage;
            while ((clientMessage = reader.readLine()) != null)
            {
                String jobType = clientMessage.trim();
                if (!jobType.equals("A") && !jobType.equals("B"))
                {
                    System.err.println("Job type must be either A or B.");
                    continue;
                }

                int jobNumber = getNextJobId();       // 1, 2, etc.
                String jobKey = jobType + jobNumber;  // "A1", "B2", etc.

                String slaveToUse = findBestSlave(jobType);
                Job inProgressJob = new Job(jobType, jobNumber, id, slaveToUse);

                synchronized (inProgressJobs)
                {
                    inProgressJobs.put(jobKey, inProgressJob);
                }

                if (slaveToUse.equals("A"))
                {
                    synchronized (slaveAwriter)
                    {
                        slaveAwriter.println(inProgressJob);
                    }
                }
                else if (slaveToUse.equals("B"))
                {
                    synchronized (slaveBwriter)
                    {
                        slaveBwriter.println(inProgressJob);
                    }
                }
            }
        } catch (Exception e)
        {
            e.printStackTrace();
            System.exit(1);
        }
    }

    private String findBestSlave(String jobType)
    {
        long potentialTimeSlaveA;
        long potentialTimeSlaveB;
        synchronized (timeLeftSlaveA)
        {
            potentialTimeSlaveA = timeLeftSlaveA.getTotalTime();
        }
        synchronized (timeLeftSlaveB)
        {
            potentialTimeSlaveB = timeLeftSlaveB.getTotalTime();
        }
        if (jobType.equals("A"))
        {
            potentialTimeSlaveA += Slave.OPTIMAL_JOB_PROCESS_TIME;
            potentialTimeSlaveB += Slave.REGULAR_JOB_PROCESS_TIME;
        } else
        {
            potentialTimeSlaveA += Slave.REGULAR_JOB_PROCESS_TIME;
            potentialTimeSlaveB += Slave.OPTIMAL_JOB_PROCESS_TIME;
        }
        if (potentialTimeSlaveA <= potentialTimeSlaveB)
        {
            synchronized (timeLeftSlaveA)
            {
                if (jobType.equals("A"))
                {
                    timeLeftSlaveA.addTime(Slave.OPTIMAL_JOB_PROCESS_TIME);
                } else
                {
                    timeLeftSlaveA.addTime(Slave.REGULAR_JOB_PROCESS_TIME);
                }
            }
            return "A";
        } else
        {
            synchronized (timeLeftSlaveB)
            {
                if (jobType.equals("A"))
                {
                    timeLeftSlaveB.addTime(Slave.REGULAR_JOB_PROCESS_TIME);
                } else
                {
                    timeLeftSlaveB.addTime(Slave.OPTIMAL_JOB_PROCESS_TIME);
                }
            }
            return "B";
        }
    }
}
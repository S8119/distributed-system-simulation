package distributedsystem;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.HashMap;

public class MasterListenToClientThread extends Thread
{
    private ServerSocket serverSocket;
    private HashMap<Integer, Job> inProgressJobs;
    private TimeTracker timeLeftSlaveA;
    private TimeTracker timeLeftSlaveB;
    private String id;

    public MasterListenToClientThread(
            ServerSocket serverSocket, HashMap<Integer, Job> inProgressJobs,
            TimeTracker timeLeftSlaveA, TimeTracker timeLeftSlaveB, String id)
    {
        this.serverSocket = serverSocket;
        this.inProgressJobs = inProgressJobs;
        this.timeLeftSlaveA = timeLeftSlaveA;
        this.timeLeftSlaveB = timeLeftSlaveB;
        this.id = id;
    }

    public void run()
    {
        try (
                Socket clientSocket = serverSocket.accept();
                PrintWriter slaveAWriter = new PrintWriter(clientSocket.getOutputStream(), true);
                PrintWriter slaveBWriter = new PrintWriter(clientSocket.getOutputStream(), true);
                BufferedReader reader = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()))
                )
        {
            String clientMessage;
            while ((clientMessage = reader.readLine()) != null)
            {
                String jobType = clientMessage.substring(0, 1);
                if (!jobType.equals("A") && !jobType.equals("B"))
                {
                    System.err.println("Job type must be either A or B.");
                    System.exit(1);
                }

                // Arbitrary initialization to avoid compilation error, will be set in the try-catch block below
                int jobNumber = 0;
                try
                {
                    jobNumber = Integer.parseInt(clientMessage.substring(1));
                } catch (NumberFormatException e)
                {
                    System.err.println("Job number must be an integer.");
                    System.exit(1);
                }

                String slaveToUse = findBestSlave(jobType);
                Job inProgressJob = new Job(jobType, jobNumber, id, slaveToUse);
                if (slaveToUse.equals("A"))
                {
                    slaveAWriter.println(inProgressJob);
                } else if (slaveToUse.equals("B"))
                {
                    slaveBWriter.println(inProgressJob);
                }
                synchronized (inProgressJobs)
                {
                    inProgressJobs.put(jobNumber, inProgressJob);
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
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
    private TimeTracker slaveATime;
    private TimeTracker slaveBTime;

    public MasterListenToClientThread(
            ServerSocket serverSocket, HashMap<Integer, Job> inProgressJobs,
            TimeTracker slaveATime, TimeTracker slaveBTime)
    {
        this.serverSocket = serverSocket;
        this.inProgressJobs = inProgressJobs;
        this.slaveATime = slaveATime;
        this.slaveBTime = slaveBTime;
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
                if (slaveToUse.equals("A"))
                {
                    slaveAWriter.println(clientMessage);
                    synchronized (inProgressJobs)
                    {
                        Job inProgressJob = new Job(jobType, jobNumber, clientMessage, "A");
                        inProgressJobs.put(jobNumber, inProgressJob);
                    }
                } else if (slaveToUse.equals("B"))
                {
                    slaveBWriter.println(clientMessage);
                    synchronized (inProgressJobs)
                    {
                        Job inProgressJob = new Job(jobType, jobNumber, clientMessage, "B");
                        inProgressJobs.put(jobNumber, inProgressJob);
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
        long potentialSlaveATime;
        long potentialSlaveBTime;
        synchronized (slaveATime)
        {
            potentialSlaveATime = slaveATime.getTotalTime();
        }
        synchronized (slaveBTime)
        {
            potentialSlaveBTime = slaveBTime.getTotalTime();
        }
        if (jobType.equals("A"))
        {
            potentialSlaveATime += Slave.OPTIMAL_JOB_PROCESS_TIME;
            potentialSlaveBTime += Slave.REGULAR_JOB_PROCESS_TIME;
        } else
        {
            potentialSlaveATime += Slave.REGULAR_JOB_PROCESS_TIME;
            potentialSlaveBTime += Slave.OPTIMAL_JOB_PROCESS_TIME;
        }
        if (potentialSlaveATime <= potentialSlaveBTime)
        {
            synchronized (slaveATime)
            {
                if (jobType.equals("A"))
                {
                    slaveATime.addTime(Slave.OPTIMAL_JOB_PROCESS_TIME);
                } else
                {
                    slaveATime.addTime(Slave.REGULAR_JOB_PROCESS_TIME);
                }
            }
            return "A";
        } else
        {
            synchronized (slaveBTime)
            {
                if (jobType.equals("A"))
                {
                    slaveBTime.addTime(Slave.REGULAR_JOB_PROCESS_TIME);
                } else
                {
                    slaveBTime.addTime(Slave.OPTIMAL_JOB_PROCESS_TIME);
                }
            }
            return "B";
        }
    }
}
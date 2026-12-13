package distributedsystem;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.HashMap;

public class MasterListenToSlaveThread extends Thread
{
    private Socket slaveSocket;
    private final PrintWriter clientAwriter;
    private final PrintWriter clientBwriter;
    private final HashMap<String, Job> inProgressJobs;
    private TimeTracker timeLeftSlave;
    private String id;

    public MasterListenToSlaveThread(Socket slaveSocket, PrintWriter clientAwriter, PrintWriter clientBwriter,
                                     HashMap<String, Job> inProgressJobs, TimeTracker timeLeftSlave, String id)
    {
        this.slaveSocket = slaveSocket;
        this.clientAwriter = clientAwriter;
        this.clientBwriter = clientBwriter;
        this.inProgressJobs = inProgressJobs;
        this.timeLeftSlave = timeLeftSlave;
        this.id = id;
    }

    public void run()
    {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(slaveSocket.getInputStream())))
        {
            String slaveMessage;
            while ((slaveMessage = reader.readLine()) != null)
            {
                String[] jobParts = slaveMessage.split(";"); // Type;JobNumber;Client;AssignedSlave
                String jobType = jobParts[0];
                int jobNumber = 0;

                try
                {
                    jobNumber = Integer.parseInt(jobParts[1]);
                }
                catch (NumberFormatException e)
                {
                    System.err.println("Job number must be an integer.");
                    System.exit(1);
                }

                String jobKey = jobType + jobNumber; // "A1", "B2", etc.
                Job completedJob;
                synchronized (inProgressJobs)
                {
                    completedJob = inProgressJobs.remove(jobKey);
                }

                if (completedJob != null)
                {
                    int timeSpent;
                    if (jobType.equals(id))
                    {
                        timeSpent = Slave.OPTIMAL_JOB_PROCESS_TIME;
                    }
                    else
                    {
                        timeSpent = Slave.REGULAR_JOB_PROCESS_TIME;
                    }

                    synchronized (timeLeftSlave)
                    {
                        timeLeftSlave.subtractTime(timeSpent);
                    }

                    String formatJob = jobKey + " sent to Slave " + id;
                    String client = completedJob.getClient();
                    if (client.equals("A"))
                    {
                        synchronized (clientAwriter)
                        {
                            clientAwriter.println("Completed: " + formatJob);
                        }
                    } else if (client.equals("B"))
                    {
                        synchronized (clientBwriter)
                        {
                            clientBwriter.println("Completed: " + formatJob);
                        }
                    }
                }
            }
        } catch (Exception e)
        {
            System.err.println("Error in MasterListenToSlaveThread: " + e.getMessage());
            System.exit(1);
        }
    }
}

package distributedsystem;

import java.io.PrintWriter;
import java.net.Socket;
import java.util.Queue;
import java.util.concurrent.LinkedBlockingDeque;
import java.util.concurrent.LinkedBlockingQueue;

public class Slave
{
    static final int OPTIMAL_JOB_PROCESS_TIME = 2000;
    static final int REGULAR_JOB_PROCESS_TIME = 10000;

    public static void main(String[] args)
    {
        if (args.length != 3 || (!args[0].equals("A") && !args[0].equals("B")))
        {
            System.err.println(
                    "Usage: java Slave <optimal job (A or B)> <master host name> <master port number>");
            System.exit(1);
        }

        String hostName = args[1];
        // Arbitrary initialization to avoid compilation error, will be set in the try-catch block below
        int portNumber = 0;
        try
        {
            portNumber = Integer.parseInt(args[2]);
        } catch (NumberFormatException e)
        {
            System.err.println("Port number must be an integer.");
            System.exit(1);
        }

        try (Socket clientSocket = new Socket(hostName, portNumber))
        {
            PrintWriter idWriter = new PrintWriter(clientSocket.getOutputStream(), true);
            idWriter.println("SLAVE:" + args[0]);

            SlaveListenToMasterThread slaveListenToMasterThread = new SlaveListenToMasterThread(clientSocket, args[0]);
            slaveListenToMasterThread.start();
            slaveListenToMasterThread.join();
        } catch (Exception e)
        {
            System.err.println("Error connecting to master: " + e.getMessage());
            System.exit(1);
        }
    }
}

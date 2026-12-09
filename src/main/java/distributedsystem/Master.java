package distributedsystem;

import java.net.ServerSocket;
import java.util.HashMap;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

public class Master
{
    public static void main(String[] args)
    {
        // We are assuming that the user will provide the port number as command line argument
        if (args.length != 1)
        {
            System.err.println(
                    "Usage: java distributedsystem.Master <port number>");
            System.exit(1);
        }

        // Arbitrary initialization to avoid compilation error, will be set in the try-catch block below
        int portNumber = 0;

        try
        {
            portNumber = Integer.parseInt(args[0]);
        } catch (NumberFormatException e)
        {
            System.err.println("Port number must be an integer.");
            System.exit(1);
        }

        HashMap<String, Job> inProgressJobs = new HashMap<>();
        TimeTracker timeLeftSlaveA = new TimeTracker();
        TimeTracker timeLeftSlaveB = new TimeTracker();

        try (ServerSocket serverSocket = new ServerSocket(portNumber))
        {
            MasterListenToClientThread listenToClientA =
                    new MasterListenToClientThread(serverSocket, inProgressJobs, timeLeftSlaveA, timeLeftSlaveB, "A");
            MasterListenToClientThread listenToClientB =
                    new MasterListenToClientThread(serverSocket, inProgressJobs, timeLeftSlaveA, timeLeftSlaveB, "B");
            listenToClientA.start();
            listenToClientB.start();

            MasterListenToSlaveThread listenToSlaveA =
                    new MasterListenToSlaveThread(serverSocket, inProgressJobs, "A");
            MasterListenToSlaveThread listenToSlaveB =
                    new MasterListenToSlaveThread(serverSocket, inProgressJobs, "B");
            listenToSlaveA.start();
            listenToSlaveB.start();

            try
            {
                listenToClientA.join();
                listenToClientB.join();
                listenToSlaveA.join();
                listenToSlaveB.join();
            } catch (InterruptedException e)
            {
                System.err.println("Thread interrupted: " + e.getMessage());
            }
        } catch (Exception e)
        {
            System.err.println("Error starting server: " + e.getMessage());
            System.exit(1);
        }
    }
}

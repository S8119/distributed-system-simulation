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
            Socket clientAsocket = null;
            Socket clientBsocket = null;
            Socket slaveAsocket  = null;
            Socket slaveBsocket  = null;
            PrintWriter clientAwriter = null;
            PrintWriter clientBwriter = null;
            PrintWriter slaveAwriter = null;
            PrintWriter slaveBwriter = null;

            int connected = 0;
            while (connected < 4)
            {
                Socket socket = serverSocket.accept();
                BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                PrintWriter out = new PrintWriter(socket.getOutputStream(), true);

                String clientOrSlaveId = in.readLine();
                if ("CLIENT:A".equals(clientOrSlaveId) && clientAsocket == null)
                {
                    clientAsocket = socket;
                    clientAwriter = out;
                    connected++;
                    System.out.println("Connected: " + clientOrSlaveId);
                } else if ("CLIENT:B".equals(clientOrSlaveId) && clientBsocket == null)
                {
                    clientBsocket = socket;
                    clientBwriter = out;
                    connected++;
                    System.out.println("Connected: " + clientOrSlaveId);
                } else if ("SLAVE:A".equals(clientOrSlaveId) && slaveAsocket == null)
                {
                    slaveAsocket = socket;
                    slaveAwriter = out;
                    connected++;
                    System.out.println("Connected: " + clientOrSlaveId);
                } else if ("SLAVE:B".equals(clientOrSlaveId) && slaveBsocket == null)
                {
                    slaveBsocket = socket;
                    slaveBwriter = out;
                    connected++;
                    System.out.println("Connected: " + clientOrSlaveId);
                }
            }

            MasterListenToClientThread listenToClientA =
                    new MasterListenToClientThread(clientAsocket, slaveAwriter, slaveBwriter, inProgressJobs,
                            timeLeftSlaveA, timeLeftSlaveB, "A");
            MasterListenToClientThread listenToClientB =
                    new MasterListenToClientThread(clientBsocket, slaveAwriter, slaveBwriter, inProgressJobs,
                            timeLeftSlaveA, timeLeftSlaveB, "B");
            listenToClientA.start();
            listenToClientB.start();

            MasterListenToSlaveThread listenToSlaveA =
                    new MasterListenToSlaveThread(slaveAsocket, clientAwriter, clientBwriter,
                            inProgressJobs, timeLeftSlaveA, "A");
            MasterListenToSlaveThread listenToSlaveB =
                    new MasterListenToSlaveThread(slaveBsocket, clientAwriter, clientBwriter, inProgressJobs,
                            timeLeftSlaveB, "B");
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

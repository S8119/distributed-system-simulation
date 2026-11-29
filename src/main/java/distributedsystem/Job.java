package distributedsystem;

public class Job
{
    private String type; //A or B
    private int id;
    private String client; // the client that submitted the job; A or B
    private String assignedSlave; // the slave that is assigned to process the job; A or B

    Job(String type, int id, String client, String assignedSlave)
    {
        this.type = type;
        this.id = id;
        this.client = client;
        this.assignedSlave = assignedSlave;
    }

    public String getType() {
        return type;
    }

    public int getId() {
        return id;
    }

    public String getClient() {
        return client;
    }

    public String getAssignedSlave()
    {
        return assignedSlave;
    }

    public void setAssignedSlave(String assignedSlave)
    {
        this.assignedSlave = assignedSlave;
    }

    @Override
    public String toString()
    {
        return type + ";" + id + ";" + client + ";" + assignedSlave;
    }
}

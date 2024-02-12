package Client;

import Shared.MessageHandler;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.channels.DatagramChannel;

public class UdpClient {
    /**
     * Number of times to run.
     */
    public static int Iterations = 30;

    /**
     * Number of bytes we're concerned with sending.
     */
    public static int Size = 8;

    /**
     * Mode to run in.  Default is RTT.
     */
    public static boolean IsRtt = true;

    /**
     * Number of longs to generate.
     */
    public static int NumberOfLongs = 1;

    /**
     * For throughput mode.  Number of times to send.
     */
    public static int NumberOfMessages = 1;

    /**
     * ARGUMENTS
     * -    Iterations (int) -  Number of times to run
     * -    Size (int)       -  Size in bytes
     *
     * @param args
     * @throws IOException
     */
    public static void main(String[] args) throws IOException {

        //TEST RUN FOR RTT: 30 1024
        //TEST RUN FOR THROUGHPUT: 30 1024 false 1024

        if(args.length > 0) {
            Iterations = Integer.parseInt(args[0]);
            if(args.length > 1) {
                Size = Integer.parseInt(args[1]);
            }
            if(args.length > 2) {
                IsRtt = Boolean.parseBoolean(args[2]);
            }
            if(args.length > 3) {
                NumberOfMessages = Integer.parseInt(args[3]);
            }
        }

        //Determine how many longs we'll want to use
        NumberOfLongs = Size / Long.BYTES;

        if(IsRtt) {
            MeasureRtt();
        }
    }

    /**
     * Measure round trip time (RTT) for UDP and write results to CSV.
     */
    public static void MeasureRtt() {
        try {
            //Get our CSV with results ready
            File f = new File("testResults-UDP-" + Size + "-RTT-" + java.time.LocalDateTime.now() + ".csv");
            BufferedWriter writer = new BufferedWriter(new FileWriter(f));

            writer.write("iteration,elapsed,allIsWell\n");

            String host = "localhost";
            int port = 26901;

            DatagramChannel client = null;
            client = DatagramChannel.open();

            client.bind(null);

            for(int i=0; i<Iterations; i++) {

                long[] baseMessages = MessageHandler.generateLongs(NumberOfLongs);
                long[] msgs = MessageHandler.xorMessageList(baseMessages);

                ByteBuffer buffer = ByteBuffer.allocate(Long.BYTES * NumberOfLongs);
                for(long msg: msgs) buffer.putLong(msg);
                InetSocketAddress serverAddress = new InetSocketAddress("localhost", port);
                buffer.flip();

                //Start timer
                long startTime = System.nanoTime();
                client.send(buffer, serverAddress);

                buffer = ByteBuffer.allocate(Long.BYTES * NumberOfLongs);
                client.receive(buffer);

                buffer.flip();

                long[] receivedMsgs = new long[NumberOfLongs];

                for (int j = 0; j < receivedMsgs.length; j++) {
                    receivedMsgs[j] = buffer.getLong();
                }

                long[] echoedMessages = MessageHandler.xorMessageList(receivedMsgs);
                boolean allIsWell = MessageHandler.validate(echoedMessages);

                //Stop timer
                long elapsed = System.nanoTime() - startTime;

                //Write to file
                writer.write(i + "," + elapsed + "," + allIsWell + "\n");

                if(allIsWell) {
                    System.out.println("All is well.");
                } else {
                    System.out.println("Mismatch occurred.");
                }
            }

            writer.close();
            client.close();
        } catch(IOException e) {
            System.err.println("Couldn't get I/O for connection.");
            e.printStackTrace();
            System.exit(1);
        }
    }

}

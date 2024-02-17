package Client;

import Shared.MessageHandler;

import java.io.*;
import java.net.Socket;
import java.net.UnknownHostException;
import java.util.concurrent.TimeUnit;

//Port range: 26900-26909
public class TcpClientMain {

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

    public static String host = "127.0.0.1";

    public static int port = 26900;

    /**
     * ARGUMENTS
     * -    Iterations (int) -  Number of times to run
     * -    Size (int)       -  Size in bytes
     *
     * @param args
     * @throws IOException
     */
    public static void main(String[] args) throws IOException {

        //TEST RUN FOR RTT: 127.0.0.1 30 1024
        //TEST RUN FOR THROUGHPUT: 127.0.0.1 30 1024 false 1024

        if(args.length > 0) {
            host = args[0];

            if(args.length > 1) {
                Iterations = Integer.parseInt(args[1]);
            }
            if(args.length > 2) {
                Size = Integer.parseInt(args[2]);
            }
            if(args.length > 3) {
                IsRtt = Boolean.parseBoolean(args[3]);
            }
            if(args.length > 4) {
                NumberOfMessages = Integer.parseInt(args[4]);
            }
        }

        //Determine how many longs we'll want to use
        NumberOfLongs = Size / Long.BYTES;

        if(IsRtt) {
            System.out.println("Running for RTT");
            runRTT();
        } else {
            System.out.println("Running for throughput");
            runThroughput();
        }
    }

    /**
     * Measures the Throughput of messages of different sizes.
     * @throws IOException
     */
    public static void runThroughput() throws IOException {
        //Get our CSV with results ready
        String timestamp = String.valueOf(java.time.LocalDateTime.now()).replaceAll(":","");
        File f = new File("testResults-" + Size + "-" + NumberOfMessages +  "-Throughput-" + timestamp + ".csv");
        BufferedWriter writer = new BufferedWriter(new FileWriter(f));

        writer.write("iteration,throughput,allIsWell\n");


        try {
            Socket socket = new Socket(host, port);
            ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
            ObjectInputStream in = new ObjectInputStream(socket.getInputStream());

            for(int i = 0; i < Iterations; i++) {
                System.out.println("Key: " + MessageHandler.getKey());

                //Generate our longs
                long[] longsToSend = MessageHandler.generateLongs(NumberOfLongs);

                //Start timer
                long startTime = System.nanoTime();

                boolean allIsWell = true;
                for(int j = 0; j < NumberOfMessages; j++) {


                    //Encode them
                    long[] encodedLongsToSend = MessageHandler.xorMessageList(longsToSend);

                    //Send them out
                    out.writeObject(encodedLongsToSend);
                    out.flush();
                    //Get echoed response
                    long ack = (long) in.readObject();

                    //Decode response
                    //Don;t need to do this
                    long decodedAck = MessageHandler.xorMessage(ack);


                    //Validate
                    allIsWell = decodedAck == 200;

                    //System.out.println("Message " + j + " of " + NumberOfMessages + " sent.");

                    out.flush();
                }
                //Stop timer
                long elapsed = System.nanoTime() - startTime;
                double inSeconds = (double) elapsed / (Math.pow(10,9));
                System.out.println("Iteration " + i + " complete");
                int numberOfBits = NumberOfMessages * Size * Byte.SIZE;
                double bitsPerSecond = (double) numberOfBits / inSeconds;
                System.out.println("bits per second: " + bitsPerSecond + " allIsWell: " + allIsWell);

                writer.write(i + "," + bitsPerSecond + "," + allIsWell + "\n");

                System.out.println("----------------");
            }

            out.flush();

            out.writeObject(MessageHandler.xorMessageList(new long[] {-1}));
            out.flush();

            socket.close();
            writer.close();
        } catch (UnknownHostException e) {
            System.err.println("Unknown host: " + host);
            e.printStackTrace();
            System.exit(1);
        } catch (IOException e) {
            System.err.println("Couldn't get I/O for connection.");
            e.printStackTrace();
            System.exit(1);
        } catch (ClassNotFoundException e) {
            System.err.println("Class not found.");
            e.printStackTrace();
            System.exit(1);
        }
    }

    /**
     * Measures the RTT of messages of different sizes.
     * @throws IOException
     */
    public static void runRTT() throws IOException {
        //Get our CSV with results ready
        String timestamp = String.valueOf(java.time.LocalDateTime.now()).replaceAll(":","");

        File f = new File("testResults-" + Size + "-RTT-" + timestamp + ".csv");
        BufferedWriter writer = new BufferedWriter(new FileWriter(f));

        writer.write("iteration,elapsed,allIsWell\n");

        Socket socket = null;
        ObjectOutputStream out = null;
        ObjectInputStream in = null;

        try {
            for(int i = 0; i < Iterations; i++) {
                socket = new Socket(host, port);
                out = new ObjectOutputStream(socket.getOutputStream());
                in = new ObjectInputStream(socket.getInputStream());

                //Generate our longs
                long[] longsToSend = MessageHandler.generateLongs(NumberOfLongs);
                //Encode them
                long[] encodedLongsToSend = MessageHandler.xorMessageList(longsToSend);

                //Start timer
                long startTime = System.nanoTime();

                //Send them out
                out.writeObject(encodedLongsToSend);

                //Get echoed response
                long[] returnedLongs = (long[]) in.readObject();

                //Decode response
                long[] decodedLongs = MessageHandler.xorMessageList(returnedLongs);


                //Validate
                boolean allIsWell = MessageHandler.validate(decodedLongs);

                //Stop timer
                long elapsed = System.nanoTime() - startTime;

                writer.write(i + "," + elapsed + "," + allIsWell + "\n");

                out.flush();
                socket.close();

                System.out.println("Finished iteration " + i);
                System.out.println("----------------");
            }

            socket = new Socket(host, port);
            out = new ObjectOutputStream(socket.getOutputStream());
            out.flush();

            out.writeObject(MessageHandler.xorMessageList(new long[] {-1}));
            out.flush();
            socket.close();

            writer.close();
        } catch (UnknownHostException e) {
            System.err.println("Unknown host: " + host);
            e.printStackTrace();
            System.exit(1);
        } catch (IOException e) {
            System.err.println("Couldn't get I/O for connection.");
            e.printStackTrace();
            System.exit(1);
        } catch (ClassNotFoundException e) {
            System.err.println("Class not found.");
            e.printStackTrace();
            System.exit(1);
        }
    }
}

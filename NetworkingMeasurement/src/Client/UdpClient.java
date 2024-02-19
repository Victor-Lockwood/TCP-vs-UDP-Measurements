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

    public static String Host = "127.0.0.1";

    public static int Port = 26901;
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
            Host = args[0];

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
            MeasureRtt();
        } else {
            MeasureThroughput();
        }
    }

    public static void MeasureThroughput() {
        try {
            DatagramChannel client = DatagramChannel.open();
            client.socket().setSoTimeout(2); //5 minutes
            InetSocketAddress serverAddress = new InetSocketAddress(Host, Port);

            client.bind(null);

            long[] baseMessages = MessageHandler.generateLongs(NumberOfLongs);

            for(int i = 0; i < Iterations; i++) {
                //Start timer
                long startTime = System.nanoTime();
                boolean allIsWell = true;

                int sleepCounter = 0;
                int delay = 2;
                for(int j=0; j < NumberOfMessages; j++) {
                    //System.out.println("Message " + j + " of " + NumberOfMessages);
                    byte[] bytes = MessageHandler.packageLongsForTransmission(baseMessages, Size);

                    ByteBuffer buffer = ByteBuffer.allocate(Size);
                    buffer.put(bytes);
                    buffer.flip();

                    client.send(buffer, serverAddress);

                    buffer = ByteBuffer.allocate(Size);
                    client.receive(buffer);

                    buffer.flip();

                    //Validate what was echoed is correct.
                    //Get echoed response - should only be one long
                    long[] ack = MessageHandler.getAndDecodeLongsFromBuffer(Long.BYTES, buffer);

                    //Validate
                    allIsWell = ack[0] == 200;
                    sleepCounter++;
                    Thread.sleep(delay);
                }
                //Stop timer
                long elapsed = System.nanoTime() - startTime;
                double sleepTime = sleepCounter * delay * (Math.pow(10, 6));
                double inSeconds = (elapsed - sleepTime) / (Math.pow(10,9));
                System.out.println("Iteration " + i + " complete");
                int numberOfBits = NumberOfMessages * Size * Byte.SIZE;
                double bitsPerSecond = (double) numberOfBits / inSeconds;
                System.out.println("bits per second: " + bitsPerSecond + " allIsWell: " + allIsWell);

                //Get our CSV with results ready
                File f = new File("testResults-UDP-" + Size + "-" + NumberOfMessages + "-Throughput" + ".csv");
                boolean exists = f.exists();
                BufferedWriter writer = new BufferedWriter(new FileWriter(f, true));

                if(!exists) {
                    writer.write("iteration,elapsed,allIsWell\n");
                }
                writer.write(i + "," + bitsPerSecond + "," + allIsWell + "\n");
                writer.close();
                System.out.println("----------------");

            }

            ByteBuffer byeBuffer = ByteBuffer.allocate(Size);
            //We give the full size so that the server can handle it properly on the other end.  Only the first
            //value will be read since it's the shutdown signal.
            byte[] bytes = MessageHandler.packageLongsForTransmission(new long[] {-1}, Size);
            byeBuffer.put(bytes);
            byeBuffer.flip();

            //Cave Johnson.  We're done here.
            client.send(byeBuffer, serverAddress);

            client.close();

        } catch (IOException e) {
            System.err.println("Couldn't get I/O for connection.");
            e.printStackTrace();
            System.exit(1);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Measure round trip time (RTT) for UDP and write results to CSV.
     */
    public static void MeasureRtt() {
        try {
            //Get our CSV with results ready
            String timestamp = String.valueOf(java.time.LocalDateTime.now()).replaceAll(":","");
            File f = new File("testResults-UDP-" + Size + "-RTT-" + timestamp + ".csv");
            BufferedWriter writer = new BufferedWriter(new FileWriter(f));

            writer.write("iteration,elapsed,allIsWell\n");



            DatagramChannel client = DatagramChannel.open();
            InetSocketAddress serverAddress = new InetSocketAddress(Host, Port);

            client.bind(null);

            for(int i=0; i<Iterations; i++) {

                long[] baseMessages = MessageHandler.generateLongs(NumberOfLongs);

                byte[] bytes = MessageHandler.packageLongsForTransmission(baseMessages, Size);

                ByteBuffer buffer = ByteBuffer.allocate(Size);
                buffer.put(bytes);
                buffer.flip();

                //Start timer
                long startTime = System.nanoTime();
                client.socket().setSoTimeout(300000); //5 minutes
                client.send(buffer, serverAddress);

                buffer = ByteBuffer.allocate(Size);
                client.receive(buffer);

                buffer.flip();

                //Validate what was echoed is correct.
                boolean allIsWell = MessageHandler.validate(MessageHandler.getAndDecodeLongsFromBuffer(Size, buffer));

                //Stop timer
                long elapsed = System.nanoTime() - startTime;

                //Write to file
                writer.write(i + "," + elapsed + "," + allIsWell + "\n");

                System.out.println("Finished iteration " + i + " allIsWell: " + allIsWell);
                System.out.println("----------------");
            }

            ByteBuffer byeBuffer = ByteBuffer.allocate(Size);
            //We give the full size so that the server can handle it properly on the other end.  Only the first
            //value will be read since it's the shutdown signal.
            byte[] bytes = MessageHandler.packageLongsForTransmission(new long[] {-1}, Size);
            byeBuffer.put(bytes);
            byeBuffer.flip();

            //Cave Johnson.  We're done here.
            client.send(byeBuffer, serverAddress);

            writer.close();
            client.close();
        } catch(IOException e) {
            System.err.println("Couldn't get I/O for connection.");
            e.printStackTrace();
            System.exit(1);
        }
    }

}

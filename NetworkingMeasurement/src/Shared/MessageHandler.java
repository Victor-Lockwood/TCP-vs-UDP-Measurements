package Shared;


import java.io.DataInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Shared handler to be used by both client and server.
 */
public class MessageHandler {

    /**
     * Key for XOR encoding.  Initial value is the seed and the value should not be modified until it's time to generate
     * a new key.
     */
    static long Key = 1337;

    /**
     * Counter for how many bytes we've processed with the current key so far.
     */
    static int EncodeCounter = 0;

    /**
     * Point at which to generate a new key.
     */
    static int EncodeThreshold = 64 / Long.BYTES;

    public static long getKey() { return Key; }

    /**
     * XOR shift the key to generate a new one.
     */
    private static void xorShift() {
        Key ^=  Key << 13;
        Key ^= Key >>> 7;
        Key ^= Key << 17;
    }

    public static long[] xorMessageList(long[] messages) {
        long[] encodedMessages = new long[messages.length];

        for(int i=0; i<messages.length; i++) {
            encodedMessages[i] = xorMessage(messages[i]);
        }

        return encodedMessages;
    }

    /**
     * XORs the given message against the current key.
     * @param message Message to encode/decode.
     * @return The encoded/decoded message.
     */
    public static long xorMessage(long message) {
        message ^= Key;

        EncodeCounter++;
        if(EncodeCounter == EncodeThreshold) {
            xorShift();
            EncodeCounter = 0;
        }

        return message;
    }

    /**
     * Validate decoded messages against generated test cases.
     * @param decodedMessages Messages to test.
     * @return
     */
    public static boolean validate(long[] decodedMessages) {
        long[] testCases = generateLongs(decodedMessages.length);
        boolean allIsWell = true;
        for(int j = 0; j < testCases.length; j++) {
            if(decodedMessages[0] == -1) break;
            if(decodedMessages[j] != testCases[j]) {
                allIsWell = false;
                System.out.println("Mismatch.");
                break;
            }
        }

        //if(allIsWell) System.out.println("All is well.");

        return allIsWell;
    }


    /**
     * Generate an array of longs of size numberOfEntries.  Sequence is squares.
     * @param numberOfEntries Number of entries in array.
     * @return Generated array pf longs.
     */
    public static long[] generateLongs(int numberOfEntries) {
        long[] generatedNumbers = new long[numberOfEntries];

        for(int i = 0; i < numberOfEntries; i++) {
            generatedNumbers[i] = (long) Math.pow(i, 2);
        }

        return generatedNumbers;
    }

    /**
     * Given a DataInputStream, extract the longs from it.
     * @param Size Number of bytes,
     * @param in The DataInputStream we're working with.
     * @return The longs received from the DataInputStream.
     * @throws IOException
     */
    public static long[] getLongsFromInputStream(int Size, DataInputStream in) throws IOException {
        ByteBuffer buffer = ByteBuffer.allocate(Size);

        //Receive encoded longs
        byte[] bytes = new byte[Size];
        in.readFully(bytes, 0, bytes.length);
        buffer.put(bytes);
        buffer.flip();

        long[] receivedLongs = new long[Size / Long.BYTES];
        for(int i = 0; i < receivedLongs.length; i++) receivedLongs[i] = buffer.getLong();

        return receivedLongs;
    }

    /**
     * Encode a list of longs then convert them to bytes for transmission.
     * @param longsToEncode Longs to encode and send.
     * @param Size Number of bytes we're working with.
     * @return A byte array representation of the encoded longs.
     */
    public static byte[] packageLongsForTransmission(long[] longsToEncode, int Size) {
        long[] longsToSendBack = MessageHandler.xorMessageList(longsToEncode);

        ByteBuffer buffer = ByteBuffer.allocate(Size);
        for(long msg: longsToSendBack) buffer.putLong(msg);
        buffer.flip();

        return buffer.array();
    }

    /**
     * For use with the UDP code.  Extract the bytes from the buffer, turn them into longs then decode them.
     * @param Size Size of data we're dealing with.
     * @param buffer ByteBuffer containing the data.
     * @return The decoded array of longs.
     */
    public static long[] getAndDecodeLongsFromBuffer(int Size, ByteBuffer buffer) {
        long[] receivedMsgs = new long[Size / Long.BYTES];

        for (int j = 0; j < receivedMsgs.length; j++) {
            receivedMsgs[j] = buffer.getLong();
        }

        return MessageHandler.xorMessageList(receivedMsgs);
    }
}

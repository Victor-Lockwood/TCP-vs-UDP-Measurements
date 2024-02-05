package Shared;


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

    public static long getKey() { return Key; }

    /**
     * XOR shift the key to generate a new one.
     * @return
     */
    public static long xorShift() {
        Key ^=  Key << 13;
        Key ^= Key >>> 7;
        Key ^= Key << 17;
        return Key;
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
        return message ^ Key;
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
            if(decodedMessages[j] != testCases[j]) {
                allIsWell = false;
                System.out.println("Mismatch.");
                break;
            }
        }

        if(allIsWell) System.out.println("All is well.");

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
     * For use in test methods so we don't screw up the key.
     * @param initialKey Key value to revert back to.
     */
    private static void resetKey(long initialKey) {
        Key = initialKey;
    }

    /**
     * Test to make sure encoding and decoding are working.
     */
    public static void testEncode() {
        long initialKey = MessageHandler.getKey();
        System.out.println("Current key: " + initialKey);

        for(int i = 0; i < 10; i++) {
            MessageHandler.xorShift();

            long message = ThreadLocalRandom.current().nextLong();
            System.out.println("Message: " + message);
            long encodedMessage = MessageHandler.xorMessage(message);
            System.out.println("Encoded message: " + encodedMessage);
            long decodedMessage = MessageHandler.xorMessage(encodedMessage);
            System.out.println("Decoded message: " + decodedMessage);

            if(decodedMessage == message) {
                System.out.println("Decoding successful.");
            } else {
                System.out.println("An issue occurred in decoding.");
            }
            System.out.println("---------------");
        }

        resetKey(initialKey);
    }

    /**
     * Test to make sure encoding and decoding lists are working.
     */
    public static void testEncodeMessages() {
        long initialKey = MessageHandler.getKey();
        System.out.println("Current key: " + initialKey);

        int listLength = 10;
        long[] messages = new long[listLength];

        for(int i=0; i<listLength; i++) {
            messages[i] = ThreadLocalRandom.current().nextLong();
        }

        long[] encodedMessages = xorMessageList(messages);
        long[] decodedMessages = xorMessageList(encodedMessages);

        boolean allIsWell = true;
        for(int i=0; i<listLength; i++) {
            if (decodedMessages[i] != messages[i]) {
                allIsWell = false;
                break;
            }
        }

        System.out.println("All is well: " + allIsWell);
    }
}

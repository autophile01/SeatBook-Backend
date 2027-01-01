/* SHA-256 HASHING ALGORITHM IN JAVA
 *
 * Java provides a class called: MessageDigest, It supports hashing algorithms such as SHA-256.
 * MessageDigest.getInstance("SHA-256"); --> This gives us a SHA-256 hashing engine. Then we'll provide our request data to it and obtain the hash.
 * SHA-256 produces bytes, but we'll convert those bytes into a hexadecimal string so that storing and comparing the hash becomes easier.
 *
 * Converting the hash into a hexadecimal string makes it easier to:
 *    1. Compare hashes using .equals().
 *    2. Store them in a database column such as VARCHAR(64).
 *    3. Debug and inspect hashes when testing.
 *
 * One small correction: raw bytes can also be stored and compared. Hexadecimal is simply more convenient for our implementation.
 */

//Deserialization (JSON → Java Object)
//Serialization   (Java Object -> JSON)

package com.aishwarya.seatbooking.util;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.nio.charset.StandardCharsets;

import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;
import com.aishwarya.seatbooking.dto.BookingRequest;

@Component
public class RequestHashUtil {

    private final JsonMapper jsonMapper;

    public RequestHashUtil(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    public String generateHash(BookingRequest bookingRequest) {

        BookingRequest canonicalRequest = new BookingRequest();

        canonicalRequest.setShowId(bookingRequest.getShowId());

        List<Long> sortedSeatIds = new ArrayList<>(bookingRequest.getShowSeatIds());

        Collections.sort(sortedSeatIds);

        canonicalRequest.setShowSeatIds(sortedSeatIds);

        String requestData = jsonMapper.writeValueAsString(canonicalRequest);

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            byte[] hashBytes = digest.digest(requestData.getBytes(StandardCharsets.UTF_8)); //This ensures consistent character encoding when generating hashes.

            StringBuilder hexString = new StringBuilder();

            for (byte b : hashBytes) {
                hexString.append(String.format("%02x", b));
            }

            return hexString.toString();

        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not available", e);
        }
    }

/*
MessageDigest.getInstance() --> Creates SHA-256 hashing engine
requestData.getBytes()      --> Converts input string into bytes
digest()                    --> Generates SHA-256 hash
StringBuilder               --> Builds hexadecimal representation
String.format("%02x", b)    --> Converts each byte into two hexadecimal characters
return                      --> Returns the final hash
*/

//TESTING THE HASH ALGOROTHM
/*We need to verify three things:
- Same input → Same hash.
- Different input → Different hash (with overwhelming probability).
- Generated Hash → Always 64 hexadecimal characters for SHA-256.
*/

//public static void main(String[] args) {
//
//    String request1 = "{\"showId\":1,\"seatIds\":[10,11]}";
//
//    String request2 = "{\"showId\":1,\"seatIds\":[10,11]}";
//
//    String request3 = "{\"showId\":1,\"seatIds\":[15,16]}";
//
//    String hash1 = generateHash(request1);
//    String hash2 = generateHash(request2);
//    String hash3 = generateHash(request3);
//
//    System.out.println("Hash 1: " + hash1);
//    System.out.println("Hash 2: " + hash2);
//    System.out.println("Hash 3: " + hash3);
//
//    System.out.println("Hash 1 == Hash 2: " + hash1.equals(hash2)); //true
//
//    System.out.println("Hash 1 == Hash 3: " + hash1.equals(hash3)); //false
//}

}
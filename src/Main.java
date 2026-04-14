import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URLEncoder;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

public class Main {

    private static final double[] ARABIC_FREQUENCIES = {
            11.6, 4.8, 3.7, 1.1, 2.8, 2.6, 1.1, 3.5,
            1.0, 4.7, 0.9, 6.5, 3.0, 2.9, 1.5, 1.7,
            0.7, 3.9, 1.0, 3.0, 2.7, 3.6, 5.3, 3.1,
            7.2, 2.5, 6.0, 6.7
    };

    private static final char[] ARABIC_LETTERS = {
            'ا','ب','ت','ث','ج','ح','خ','د','ذ','ر','ز','س','ش','ص',
            'ض','ط','ظ','ع','غ','ف','ق','ك','ل','م','ن','ه','و','ي'
    };

    public static void main(String[] args) throws Exception {
        Scanner sc = new Scanner(System.in);

        System.out.print("Enter the API Key: ");
        String apiKey = sc.nextLine().trim();

        System.out.print("Enter the plaintext: ");
        String plaintext = sc.nextLine();

        String translatedText = translateText(apiKey, plaintext);
        System.out.println("Translated Text: " + translatedText);

        System.out.print("Enter Caesar shift key: ");
        int shift = Integer.parseInt(sc.nextLine());

        String encryptedText = encryptArabicCaesar(translatedText, shift);
        System.out.println("Encrypted Text: " + encryptedText);

        String decryptedGuess = decryptUsingFrequencyAnalysisArabic(encryptedText);
        System.out.println("Decrypted Guess: " + decryptedGuess);

        sc.close();
    }

    public static String translateText(String apiKey, String text) throws Exception {
        String encodedText = URLEncoder.encode(text, StandardCharsets.UTF_8);
        String urlStr = "https://translation.googleapis.com/language/translate/v2"
                + "?key=" + URLEncoder.encode(apiKey, StandardCharsets.UTF_8)
                + "&q=" + encodedText
                + "&target=ar"
                + "&format=text";

        URL url = new URL(urlStr);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");

        int status = conn.getResponseCode();

        BufferedReader br;
        if (status >= 200 && status < 300) {
            br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
        } else {
            br = new BufferedReader(new InputStreamReader(conn.getErrorStream(), StandardCharsets.UTF_8));
        }

        StringBuilder response = new StringBuilder();
        String line;
        while ((line = br.readLine()) != null) {
            response.append(line);
        }
        br.close();
        conn.disconnect();

        String responseStr = response.toString();

        if (status < 200 || status >= 300) {
            return "ERROR: " + responseStr;
        }

        String marker = "\"translatedText\": \"";
        int start = responseStr.indexOf(marker);

        if (start == -1) {
            marker = "\"translatedText\":\"";
            start = responseStr.indexOf(marker);
        }

        if (start == -1) {
            return "ERROR: Translation not found in response: " + responseStr;
        }

        start += marker.length();
        int end = responseStr.indexOf("\"", start);

        if (end == -1) {
            return "ERROR: Translation end not found in response: " + responseStr;
        }

        String translated = responseStr.substring(start, end);

        translated = translated.replace("&#39;", "'");
        translated = translated.replace("&quot;", "\"");
        translated = translated.replace("&amp;", "&");

        return translated;
    }

    public static String encryptArabicCaesar(String text, int shift) {
        StringBuilder result = new StringBuilder();

        for (char c : text.toCharArray()) {
            int index = getArabicLetterIndex(c);

            if (index != -1) {
                int newIndex = (index + shift) % ARABIC_LETTERS.length;
                result.append(ARABIC_LETTERS[newIndex]);
            } else {
                result.append(c);
            }
        }

        return result.toString();
    }

    public static String decryptWithShiftArabic(String text, int shift) {
        StringBuilder result = new StringBuilder();

        for (char c : text.toCharArray()) {
            int index = getArabicLetterIndex(c);

            if (index != -1) {
                int newIndex = (index - shift + ARABIC_LETTERS.length) % ARABIC_LETTERS.length;
                result.append(ARABIC_LETTERS[newIndex]);
            } else {
                result.append(c);
            }
        }

        return result.toString();
    }

    public static String decryptUsingFrequencyAnalysisArabic(String ciphertext) {
        String bestDecryption = "";
        double lowestChiSquare = Double.MAX_VALUE;

        for (int shift = 0; shift < ARABIC_LETTERS.length; shift++) {
            String decryptedText = decryptWithShiftArabic(ciphertext, shift);
            double chiSquare = calculateChiSquareArabic(decryptedText);

            if (chiSquare < lowestChiSquare) {
                lowestChiSquare = chiSquare;
                bestDecryption = decryptedText;
            }
        }

        return bestDecryption;
    }

    public static double calculateChiSquareArabic(String text) {
        int[] letterCounts = new int[ARABIC_LETTERS.length];
        int totalLetters = 0;

        for (char c : text.toCharArray()) {
            int index = getArabicLetterIndex(c);
            if (index != -1) {
                letterCounts[index]++;
                totalLetters++;
            }
        }

        if (totalLetters == 0) {
            return Double.MAX_VALUE;
        }

        double chiSquare = 0.0;

        for (int i = 0; i < ARABIC_LETTERS.length; i++) {
            double observed = letterCounts[i];
            double expected = totalLetters * ARABIC_FREQUENCIES[i] / 100.0;

            if (expected > 0) {
                chiSquare += Math.pow(observed - expected, 2) / expected;
            }
        }

        return chiSquare;
    }

    public static int getArabicLetterIndex(char c) {
        for (int i = 0; i < ARABIC_LETTERS.length; i++) {
            if (ARABIC_LETTERS[i] == c) {
                return i;
            }
        }
        return -1;
    }
}
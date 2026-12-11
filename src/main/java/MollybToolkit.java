/**
 *
 * @copyright 2020 Wolfgang Hauptfleisch <dev@augmentedlogic.com>
 * Apache Licence Version 2.0
 * This file is part of mollyb
 *
 **/
package com.augmentedlogic.mollyb;

import java.net.*;
import java.util.*;
import java.io.*;
import java.nio.file.*;
import java.util.regex.*;
import static java.nio.file.Paths.get;
import java.io.IOException;
import java.nio.ByteBuffer;

import javax.net.ssl.SSLContext;
import javax.net.ssl.X509ExtendedKeyManager;
import javax.net.ssl.X509ExtendedTrustManager;
import java.security.cert.X509Certificate;
import java.security.KeyStore;
import javax.net.ssl.*;


/**
 * various helper methods
 **/
public class MollybToolkit {

    /**
     * clean a path from unwanted elements
     *
     * @param file_path the path to clean
     * @return the cleaned path
     **/
    public static String sanitizeFilePath(String file_path) {
        return file_path.replaceAll("[\\.]{2,}", "");
    }

    /**
     * check if a static file is a media file
     *
     * @param path_to_file the file to check
     * @return boolean if file is media file or not
     */
    public static Boolean isMediaFile(String path_to_file) {
        if(path_to_file.toLowerCase().endsWith(".jpg")
                || path_to_file.toLowerCase().endsWith(".jpeg")
                || path_to_file.toLowerCase().endsWith(".png")
                || path_to_file.toLowerCase().endsWith(".bmp")
                || path_to_file.toLowerCase().endsWith(".tga")
                || path_to_file.toLowerCase().endsWith(".mp3")
                || path_to_file.toLowerCase().endsWith(".ogg")
                || path_to_file.toLowerCase().endsWith(".oga")
                || path_to_file.toLowerCase().endsWith(".wav")
                || path_to_file.toLowerCase().endsWith(".webp")
                || path_to_file.toLowerCase().endsWith(".mp4")
                || path_to_file.toLowerCase().endsWith(".webm")
                || path_to_file.toLowerCase().endsWith(".gif")) {
            return true;
        }
        return false;
    }

    /**
    * get the mimetype of the media file
    *
    * @param path the path to the file to check
    * @throws IOException if file does not exist
    * @return the mimetype
    */
    public static HashMap getMediaInfo(String path) throws IOException {
        //String mime = null;
        //long fileSizeInBytes = 0;
        HashMap<String, Object> info = new HashMap<String, Object>();
        try {
            info.put("mime", Files.probeContentType(Paths.get(path)));
            info.put("size", Files.size(Paths.get(path)));
        } catch(Exception e) {
            new LogTool().error(LogTool.getLogPoint(), e);
        }
        return info;
    }

    /**
     * check if a file exists
     *
     * @param path_to_file the file to check
     * @return false if file does not exist
     */
    public static Boolean fileExists(String path_to_file) {
        File f = new File(path_to_file);
        if(f.exists() && !f.isDirectory()) {
            return true;
        }
        return false;
    }

    /**
     * match a handler path to the url path
     *
     * @param handler_path the path set in addHandler which may contain a wildcard
     * @param path_to_match  the path extracted from the url
     * @return true when match was found
     **/
    protected static boolean matchHandler(String handler_path, String path_to_match) {

        if (handler_path.length() == 0 && path_to_match.length() == 0) {
            return true;
        }

        if (handler_path.length() > 1 && handler_path.charAt(0) == '*') {
            int i=0;
            while (i+1<handler_path.length() && handler_path.charAt(i+1) == '*') {
                i++;
                handler_path=handler_path.substring(i);
            }
        }

        if (handler_path.length() > 1 && handler_path.charAt(0) == '*' && path_to_match.length() == 0) {
            return false;
        }

        if ((handler_path.length() > 1 && handler_path.charAt(0) == '?') || (handler_path.length() != 0 && path_to_match.length() != 0 &&
                handler_path.charAt(0) == path_to_match.charAt(0))) {
            return matchHandler(handler_path.substring(1), path_to_match.substring(1));
        }

        if (handler_path.length() > 0 && handler_path.charAt(0) == '*') {
            return matchHandler(handler_path.substring(1), path_to_match) || matchHandler(handler_path, path_to_match.substring(1));
        }

        return false;
    }

    /**
     * extract the path from the URL
     *
     * @param url URL object
     * @throws Exception on invalid URL
     * @return the extracted path
     */
    protected static String extractPath(URL url) throws Exception {
        String path = null;
        try {
            path = url.getPath();
        } catch(Exception e) {
            new LogTool().error(LogTool.getLogPoint(), e);
        }
        return path;
    }


    /**
     * setup a Trust manager for client certificates that accepts self-signed certs
     *
     * @return the trust manager
     */
    protected static TrustManager[] setupTrustManager() {
        TrustManager[] trust_all_clients = null;

        try {

            // We allow the TrustManager to trust all client certificates
            trust_all_clients = new TrustManager[] {
            new X509TrustManager() {
                public X509Certificate[] getAcceptedIssuers() {
                    return new X509Certificate[0];
                }
                public void checkClientTrusted(X509Certificate[] certs, String authType) {
                    // Do nothing: Gemini uses self-signed client certificates (TOFU)
                }
                public void checkServerTrusted(X509Certificate[] certs, String authType) {}
            }
            };


        } catch(Exception e) {

        }

        return trust_all_clients;

    }

}



/**
 *
 * @copyright 2026 Wolfgang Hauptfleisch <dev@augmentedlogic.com>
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
import java.net.URL;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

/**
 *
 **/
public class Request {

    /**
     * client certificate was provided
     **/
    public static final int CLIENT_CERT_OK = 3;
    /**
     * client certificate was not provided
     **/
    public static final int CLIENT_CERT_NOT_AVAILABLE = 1;
    /**
     * client certificate expired
     **/
    public static final int CLIENT_CERT_EXPIRED = 2;

    private String path = null;
    private String query_string = null;
    private String remote_address = null;
    private String client_identity_fingerprint = null;
    private String client_identity_name = null;
    private int client_identity_status = 0;
    private byte[] client_identity_encoded;

    /**
     * set the remote address and parse the request path
     *
     * @param remote_address the clients IP address
     * @param request_path the path as sent by the client
     * @throws Exception if URL is invalid
     **/
    protected void processRequest(String remote_address, String request_path) throws Exception {

        this.remote_address = remote_address;
        URL url = new URL(request_path);
        try {
            this.path = url.getPath();
            this.query_string = url.getQuery();
        } catch(Exception e) {
            new LogTool().error(LogTool.getLogPoint(), e);
        }
    }

    /**
     * set the sha-256 fingerprint of the client identity
     *
     * @param fingerprint sha-256 of the client cert
     **/
    protected void setClientIdentityFingerprint(String fingerprint) {
        this.client_identity_fingerprint = fingerprint;
    }

    /**
     * set the encoded byte string of the client identity
     *
     * @param encoded byte string
     **/
    protected void setClientIdentityEncoded(byte[] encoded) {
        this.client_identity_encoded = encoded;
    }

    /**
     * set the client identity status
     *
     * @param status indicating if cert is available or why it has failed
     **/
    protected void setClientIdentityStatus(int status) {
        this.client_identity_status = status;
    }

    /**
     * set the client identity name
     *
     * @param name the client certificate's human readable name
     **/
    protected void setClientIdentityName(String name) {
        this.client_identity_name = name;
    }


    /**
     * get the path from the requested URL
     *
     * @return the URL path
     **/
    public String getPath() {
        return this.path;
    }

    /**
     * get the query from the URL if one exists
     *
     * @return the query string
     **/
    public String getQuery() {

        try {
            if(this.query_string != null) {
                query_string = java.net.URLDecoder.decode(query_string, StandardCharsets.UTF_8.name());
            }
        } catch(Exception e) {
            new LogTool().error(LogTool.getLogPoint(), e);
        }
        return this.query_string;
    }

    /**
     * get the coients IP address
     *
     * @return the clients IP address
     **/
    public String getRemoteAddress() {
        return this.remote_address;
    }


    /**
     * get the fingerprint
     *
     * @return the fingerprint
     **/
    public String getClientIdentityFingerprint() {
        return this.client_identity_fingerprint;
    }

    /**
     * get the encoded client certificate
     *
     * @return the encoded certificate
     **/
    public byte[] getClientIdentityEncoded() {
        return this.client_identity_encoded;
    }


    /**
     * get the client_identity_reason
     *
     * @return the client_identity_status
     **/
    public int getClientIdentityStatus() {
        return this.client_identity_status;
    }

    /**
     * get the client identity name
     *
     * @return name of the client certificate
     **/
    public String getClientIdentityName() {
        return this.client_identity_name;
    }

    /**
     * check if a query exists (convinience method)
     *
     * @return true if there is a query string
     **/
    public Boolean hasQuery() {
        if(this.query_string != null) {
            return true;
        }
        return false;
    }

}

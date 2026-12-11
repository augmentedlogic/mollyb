/**
 *
 * @copyright 2026 Wolfgang Hauptfleisch <dev@augmentedlogic.com>
 * Apache Licence Version 2.0
 * This file is part of mollyb
 *
 **/
package com.augmentedlogic.mollyb;

import java.util.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutionException;

import javax.security.cert.*;
import javax.net.ssl.*;
import java.security.cert.CertificateException;
import java.security.cert.CertificateExpiredException;
import java.security.cert.CertificateNotYetValidException;

import java.security.MessageDigest;
import java.security.cert.Certificate;
import java.security.cert.X509Certificate;
import java.util.HexFormat;


/**
 *  This class extracts information from the client certificate
 **/
class ClientIdentity {

    private String name = null;
    private String fingerprint = null;
    private int status = 1;
    private byte[] encoded;

    public void parse(SSLSocket socket) throws Exception {

        try {

            Certificate[] certs = socket.getSession().getPeerCertificates();
            X509Certificate clientCert = (X509Certificate) certs[0];

            // check validity and extract details
            clientCert.checkValidity();
            this.name = clientCert.getSubjectX500Principal().getName();
            this.encoded = clientCert.getEncoded();

            // create hash sha-256 hex
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(clientCert.getEncoded());
            this.fingerprint = HexFormat.of().formatHex(hash);
            this.status = 3;

        } catch (SSLPeerUnverifiedException e) {
            this.status = 1;
            // Status 1: peer not authenticated
            // No certificate was sent by the client

        } catch (java.security.cert.CertificateExpiredException | java.security.cert.CertificateNotYetValidException e) {
            this.status = 2;
            // Status 2: Certificate is outside its valid date range
            // recommended response is: "62 Certificate not valid"
        }

    }

    public String getName() {
        return this.name;
    }

    public byte[] getEncoded() {
        return this.encoded;
    }

    public String getFingerprint() {
        return this.fingerprint;
    }

    public int getStatus() {
        return this.status;
    }


}

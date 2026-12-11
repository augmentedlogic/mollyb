/**
 *
 * @copyright 2026 Wolfgang Hauptfleisch <dev@augmentedlogic.com>
 * Apache Licence Version 2.0
 * This file is part of mollyb
 *
 **/
package com.augmentedlogic.mollyb;

import java.nio.channels.*;
import java.util.*;
import java.io.*;
import java.nio.*;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutionException;
import java.lang.reflect.*;
import java.lang.Object;
import javax.net.ssl.*;

/**
 * service thread thrown by MollybService
 */
class ServiceThread {

    private int so_timeout = 50000;
    private boolean debug = false;
    private String webroot = null;
    private String custom_not_found = null;
    private Object handler = null;
    private LinkedHashMap<String, Object> handlers = null;
    private Boolean is_embedded = true;
    private HashMap<String, Object> access_log_obj = new HashMap<String, Object>();
    private double benchmark_start = 0;

    /**
     * constructor
     */
    @SuppressWarnings("unchecked")
    public ServiceThread(int so_timeout, String webroot, LinkedHashMap handlers, String custom_not_found, Boolean is_embedded, boolean debug) {
        this.benchmark_start = Long.valueOf(String.valueOf(System.currentTimeMillis()));
        this.debug = debug;
        this.handlers = handlers;
        this.webroot = webroot;
        this.so_timeout = so_timeout;
        this.is_embedded = is_embedded;
        this.custom_not_found = custom_not_found;
    }

    /**
     * handles the request
     **/
    public void handle(SSLSocket socket) {

        int response_status = 20;
        long payload_size = 0;
        String final_path = null;
        String received_path = null;
        Boolean is_media = false;
        Boolean is_feed = false;

        try (socket;
                    BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));

                    PrintWriter out = new PrintWriter(socket.getOutputStream(), true)) {
            OutputStream data_out = socket.getOutputStream();


            try {
                socket.setSoTimeout(this.so_timeout);
                if(this.debug == true) {
                    new LogTool().debug("Connected: " + socket.getRemoteSocketAddress() +
                                        " | Protocol: " + socket.getSession().getProtocol());
                }


                // getting the remote_address
                String remote_address=(((InetSocketAddress) socket.getRemoteSocketAddress()).getAddress()).toString().replace("/","");
                this.access_log_obj.put("remote_address", remote_address);

                Request request = new Request();
                String requestLine = in.readLine();
                String replaced = requestLine.replace("gemini:", "http:");
                request.processRequest(remote_address, replaced);

                if(this.debug == true) {
                    new LogTool().debug("REMOTE: " + request.getRemoteAddress());
                    new LogTool().debug("PATH: " + request.getPath());
                    new LogTool().debug("QUERY: " + request.getQuery());
                }

                // the routing decision, only if run as embedded
                if(this.is_embedded == true) {
                    String path_to_match = request.getPath();
                    Iterator it = this.handlers.entrySet().iterator();
                    while (it.hasNext()) {
                        Map.Entry pair = (Map.Entry) it.next();
                        String handler_path = (String) pair.getKey();
                        if(MollybToolkit.matchHandler(handler_path, path_to_match) == true) {
                            this.handler = (Object) pair.getValue();
                            break;
                        }
                    }
                }

                if (requestLine == null
                        || requestLine.length() == 0
                        || requestLine.length() > 2048
                        || requestLine.startsWith("gemini:") == false
                        || requestLine.contains(" ")) {

                    response_status = 59;
                    received_path = "invalid";
                    out.print(Response.BAD_REQUEST + "\r\n");

                } else {
                    if(this.debug == true) {
                        new LogTool().debug("REQUEST: " + requestLine);
                    }

                    received_path = MollybToolkit.extractPath(new URL(replaced));
                    received_path = MollybToolkit.sanitizeFilePath(received_path);

                    if(received_path.endsWith(".gmi")) {
                        final_path = this.webroot + received_path;
                    } else if (MollybToolkit.isMediaFile(received_path) == true) {
                        is_media = true;
                        final_path = this.webroot + received_path;
                    } else if (received_path.endsWith(".xml") || received_path.endsWith(".rss")) {
                        is_feed = true;
                        final_path = this.webroot + received_path;
                    } else {
                        final_path = this.webroot + received_path + "/index.gmi";
                    }

                    // DEBUG ONLY
                    if(this.debug == true) {
                        new LogTool().debug("LOOKUP:" + final_path);
                        new LogTool().debug("MEDIA: " + is_media);
                    }

                    // if the request is supposed to be processed by a handler
                    // embedded use only
                    if(this.handler != null) {

                        if(this.is_embedded == true) {
                            try {
                                ClientIdentity ci = new ClientIdentity();
                                ci.parse(socket);
                                request.setClientIdentityStatus(ci.getStatus());
                                if(ci.getStatus() == 3) {
                                    request.setClientIdentityFingerprint(ci.getFingerprint());
                                    request.setClientIdentityEncoded(ci.getEncoded());
                                    request.setClientIdentityName(ci.getName());
                                }
                            } catch(Exception e) {
                                // we add this to the error log later
                            }

                            if(this.debug == true) {
                                new LogTool().debug("SERVER: Serving dynamic content");
                            }
                            Response dynamic_response = new Response();

                            try {
                                Response pass_response = new Response();
                                Class[] parameterTypes = new Class[] {Request.class, Response.class};
                                Object[] arguments = new Object[] { request, pass_response };
                                Method m = this.handler.getClass().getMethod("handle", parameterTypes);
                                dynamic_response = (Response) m.invoke(this.handler, arguments);
                                out.print(dynamic_response.getHeader() + "\r\n");
                                for( String line : dynamic_response.getBody()) {
                                    out.print(line);
                                }
                                payload_size = dynamic_response.getPayloadSize();

                            } catch(Exception e) {
                                Thread t = Thread.currentThread();
                                t.getUncaughtExceptionHandler().uncaughtException(t, e);
                            }
                        }

                        // requested file does not exist
                    } else if(!MollybToolkit.fileExists(final_path)) {
                        if(this.custom_not_found != null) {
                            if(this.debug == true) {
                                new LogTool().debug("RESPONSE: serving custom not found: " + this.custom_not_found);
                            }
                            Response response = new Response();
                            out.print("20 text/gemini\r\n");
                            ArrayList<String> payload = response.getStaticPayload(this.custom_not_found);
                            payload_size = response.getPayloadSize();
                            for( String line : payload) {
                                out.print(line);
                            }
                        } else {
                            out.print(Response.NOT_FOUND + "\r\n");
                        }
                        response_status = 51;
                        // if the requested file is a media file
                    } else if(is_media == true) {
                        // media files are written directly
                        // to the OutputStream via Files.copy
                        @SuppressWarnings("unchecked")
                        HashMap<String, Object> info = MollybToolkit.getMediaInfo(final_path);
                        String media_mimetype = (String) info.get("mime");
                        payload_size = (long) info.get("size");
                        String header = "20 " + media_mimetype + "\r\n";
                        data_out.write(header.getBytes(StandardCharsets.UTF_8));
                        Files.copy(Paths.get(final_path), data_out);
                        // if the requested file is a feed (xml)
                    } else if(is_feed == true) {
                        Response response = new Response();
                        out.print("20 text/xml\r\n");
                        ArrayList<String> payload = response.getStaticPayload(final_path);
                        payload_size = response.getPayloadSize();
                        for( String line : payload) {
                            out.print(line);
                        }
                    } else {
                        if(this.debug == true) {
                            new LogTool().debug("SERVER: Serving static content");
                        }

                        Response response = new Response();
                        out.print(Response.OK + "\r\n");
                        ArrayList<String> payload = response.getStaticPayload(final_path);
                        payload_size = response.getPayloadSize();
                        for( String line : payload) {
                            out.print(line);
                        }
                        out.print("\r\n");
                    }


                }
                data_out.flush();
                out.flush();

                // for logging purposes, we add a "/" to the root path
                if(received_path == "") {
                    received_path = "/";
                }
                this.access_log_obj.put("response_status", response_status);
                this.access_log_obj.put("path", received_path);
                this.access_log_obj.put("payload_size", payload_size);
                double t = ( ( Long.valueOf(String.valueOf(System.currentTimeMillis())) - this.benchmark_start ) / 1000.0000 );
                this.access_log_obj.put("took", t);
                new LogTool().access(this.access_log_obj);

            } catch (Exception e) {

                new LogTool().debug("Handling error: " + e.getMessage());

            }

            // cleanup
            socket.shutdownOutput();
            socket.close();

        } catch (IOException e) {
            if(this.debug == true) {
                new LogTool().debug("Client error: " + e.getMessage());
            }
        }

    }


}


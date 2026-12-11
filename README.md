# mollyb

mollyb (pronounced "mol·lib") is a standalone gemini protocol server and library written in java.

## Supported features

* serves .gmi files

* automatically looks for index.gmi in a directory

* uses TLS (1.3)

* allows to set a default "not found" page

* serves media files of type image/jpeg, image/png and image/gif

* serves feed/xml files

* writes a basic access log (if so configured)

* returns a custom "File not found" page (if set) if file or path does not exist

* dynamic pages/input handling: embedded use only (no cgi support)

* client certificate (identities) handling, embedded use only, since 0.8.6

### Currently unsupported features

* CGI (maybe in the future, no promise)

### Features that might be supported in the future

* directory index listing

* SNI support for multiple domains 

## Setup

### Build

Assuming you have some recent JDK and maven installed:

* clone the repository

* inside the folder, run

```
mvn package
```

The resulting jar can then be found in target/mollyb-server.jar

### TLS

See the certifcates.sh exacmple in the scripts/ folder for how to generate self-signed certificate and keystore file for a domain.

## 1. As a standalone server for static files

### Configuration

* Copy the config/config.ini-dist file to config/config.ini

* Set the required parameters, such as the path to your webroot

### Starting the server

```
java -jar target/mollyb-server.jar /path/to/your/config.ini
```

### Example config.ini

```
[service]
port = 1965
bind = localhost
webroot = /var/www
debug = 0
 
; setting a logfile is optional
access_log = /path/to/access.log
debug_log = /path/to/debug.log
 
[security]
keystore = /path/to/keystore.jks
password = mysecret
; only if your key password differs from the keystore password
key_password = mysecret

```

### Does it work?

Sort of, yes.

gemini://molly.augmentedlogic.com


## 2. Mollyb as a library to create a java application server for the gemini space 

You can get mollyb from maven central

```
<dependency>
    <groupId>com.augmentedlogic</groupId>
    <artifactId>mollyb</artifactId>
    <version>0.8.6</version>
</dependency>
```

### Setting up the embedded service

```java
import com.augmentedlogic.mollyb.MollybService;

public class Main {

    public static void main( String[] args ) {

        MollybService ms = new MollybService("0.0.0.0", 1965);
        // optional: if you want debug output
        ms.setDebug(true);

        ms.setWebroot("/path/to/your/webroot");
        ms.setKeystore("/path/to/your/keystore.jks");
        ms.setKeystorePassword("mysecret");

        // optional: if your key password differs from the keystore password
        ms.setKeyPassword("mysecret");

        // optional: set a custom not found page
        ms.setCustomNotFound("/path/to/your/not_found.gmi");

        // optional: logging
        ms.setAccessLog("/path/to/your/access.log");

        // add a path that will be handle dynamically
        ms.addHandler("/dynamic", new ExampleHandler());

        // another handler that can do client identity verification
        ms.addHandler("/secret", new SecretHandler());

        try {
            ms.start();
        } catch(Exception e) {
            System.out.println(e);
        }
    }

}
```

Note that addHandler() accepts both exact pathes as well as wildcards, e.g. :

```java

ms.addHandler("/dynamic", new ExampleHandler());

or 

ms.addHandler("/projects/*", new ExampleHandler());

```
### Handler example

Now you need a handler, as an example, a handler that will take an input:


```java

import com.augmentedlogic.mollyb.GeminiHandler;
import com.augmentedlogic.mollyb.Request;
import com.augmentedlogic.mollyb.Response;

    public class ExampleHandler implements GeminiHandler
    {

      public Response handle(Request request, Response response)
      {

            if(request.getQuery() == null) {

                response.log.debug("client is " + request.getRemoteAddress());
                response.setHeader(Response.INPUT_REQUIRED);

            } else {

                response.setHeader(Response.OK);
                response.log.debug("data recieved: " + request.getQuery());

                response.addBody("# Hello World");
                response.addBody("This is a dynamic page");
                response.addBody("QUERY was:" + request.getQuery());
                response.addBody("FROM:" + request.getRemoteAddress());
            }
            return response;
      }

    }

```
### Handler example with client identity

Now an example for a handler that deals with client identity verification.

```java

import com.augmentedlogic.mollyb.GeminiHandler;
import com.augmentedlogic.mollyb.Request;
import com.augmentedlogic.mollyb.Response;
 
    public class SecretHandler implements GeminiHandler
    {
 
      public Response handle(Request request, Response response)
      {
 
            if(request.getClientIdentityFingerprint() == null) {
 
                response.setHeader("60 Client certificate required");
 
            } else {

                response.setHeader(Response.OK);
                response.addBody("# Hello There");
                // The client certificate fingerprint is a sha-256 hashed string
                response.addBody("Fingerprint: " + request.getClientIdentityFingerprint());
                // The human readable name of the client certificate such as "CN=whatever"
                // This is not unique and should not be used to identify the client
                response.addBody("Name: " + request.getClientIdentityName());

            }
            return response;
      }
 
    }

```


## Changelog

### v0.8.6

* Client Identity (client certificate) handling for embedded use

### v0.8.1

* switch to executor for multithreading

* mitigate TLS 1.3 problems with some clients

* compile target is now java 17

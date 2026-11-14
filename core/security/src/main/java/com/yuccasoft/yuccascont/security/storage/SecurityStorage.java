package com.yuccasoft.yuccascont.security.storage;

import com.yuccasoft.yuccascont.security.exception.SecurityException;

import java.security.cert.X509Certificate;
import java.util.List;

public interface SecurityStorage {
    List<X509Certificate> loadCertificateChain() throws SecurityException;

    void saveCertificateChain(List<X509Certificate> chain) throws SecurityException;
}
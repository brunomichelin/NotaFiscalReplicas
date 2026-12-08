package org.michelin.nfse.service;

import org.michelin.nfse.config.NfseProperties;
import org.springframework.stereotype.Service;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

import javax.xml.XMLConstants;
import javax.xml.crypto.dsig.CanonicalizationMethod;
import javax.xml.crypto.dsig.DigestMethod;
import javax.xml.crypto.dsig.Reference;
import javax.xml.crypto.dsig.SignatureMethod;
import javax.xml.crypto.dsig.Transform;
import javax.xml.crypto.dsig.XMLSignature;
import javax.xml.crypto.dsig.XMLSignatureFactory;
import javax.xml.crypto.dsig.dom.DOMSignContext;
import javax.xml.crypto.dsig.keyinfo.KeyInfo;
import javax.xml.crypto.dsig.keyinfo.KeyInfoFactory;
import javax.xml.crypto.dsig.keyinfo.X509Data;
import javax.xml.crypto.dsig.spec.C14NMethodParameterSpec;
import javax.xml.crypto.dsig.spec.TransformParameterSpec;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import javax.xml.validation.SchemaFactory;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.file.Path;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.cert.X509Certificate;
import java.util.List;

@Service
public class DpsXmlService {

    private final NfseProperties properties;

    public DpsXmlService(NfseProperties properties) {
        this.properties = properties;
    }

    public String validateAndSign(String xml) throws Exception {
        Document document;
        try {
            document = parse(xml);
            validate(document);
        } catch (SAXException exception) {
            throw new IllegalArgumentException("O XML informado não atende ao schema DPS: " + exception.getMessage(), exception);
        }
        Element infoDps = findInfoDps(document);
        String id = infoDps.getAttribute("Id");
        if (id.isBlank()) {
            throw new IllegalArgumentException("O elemento infDPS precisa ter o atributo Id.");
        }
        infoDps.setIdAttribute("Id", true);
        sign(document, id);
        return serialize(document);
    }

    private void validate(Document document) throws Exception {
        var schemaFactory = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
        schemaFactory.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        schemaFactory.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "file");
        var schema = schemaFactory.newSchema(Path.of(properties.dpsSchemaPath()).toFile());
        var validator = schema.newValidator();
        validator.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        validator.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "file");
        validator.validate(new DOMSource(document));
    }

    private Document parse(String xml) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        factory.setXIncludeAware(false);
        factory.setExpandEntityReferences(false);
        return factory.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
    }

    private Element findInfoDps(Document document) {
        var nodes = document.getElementsByTagNameNS("*", "infDPS");
        if (nodes.getLength() != 1 || !(nodes.item(0) instanceof Element element)) {
            throw new IllegalArgumentException("A DPS deve conter exatamente um elemento infDPS.");
        }
        return element;
    }

    private void sign(Document document, String id) throws Exception {
        KeyStore keyStore = KeyStore.getInstance("PKCS12");
        char[] password = properties.certificatePassword().toCharArray();
        try (var input = java.nio.file.Files.newInputStream(Path.of(properties.certificatePath()))) {
            keyStore.load(input, password);
        }

        var aliases = keyStore.aliases();
        String alias = null;
        while (aliases.hasMoreElements()) {
            String candidate = aliases.nextElement();
            if (keyStore.isKeyEntry(candidate)) {
                alias = candidate;
                break;
            }
        }
        if (alias == null) {
            throw new IllegalStateException("O certificado A1 não contém uma chave privada.");
        }

        PrivateKey privateKey = (PrivateKey) keyStore.getKey(alias, password);
        X509Certificate certificate = (X509Certificate) keyStore.getCertificate(alias);
        if (privateKey == null || certificate == null) {
            throw new IllegalStateException("Não foi possível carregar a chave privada e o certificado A1.");
        }

        XMLSignatureFactory signatureFactory = XMLSignatureFactory.getInstance("DOM");
        Reference reference = signatureFactory.newReference(
                "#" + id,
                signatureFactory.newDigestMethod(DigestMethod.SHA256, null),
                List.of(
                        signatureFactory.newTransform(Transform.ENVELOPED, (TransformParameterSpec) null),
                        signatureFactory.newTransform(CanonicalizationMethod.INCLUSIVE, (TransformParameterSpec) null)
                ),
                null,
                null
        );
        var signedInfo = signatureFactory.newSignedInfo(
                signatureFactory.newCanonicalizationMethod(
                        CanonicalizationMethod.INCLUSIVE,
                        (C14NMethodParameterSpec) null
                ),
                signatureFactory.newSignatureMethod(SignatureMethod.RSA_SHA256, null),
                List.of(reference)
        );

        KeyInfoFactory keyInfoFactory = signatureFactory.getKeyInfoFactory();
        X509Data x509Data = keyInfoFactory.newX509Data(List.of(certificate));
        KeyInfo keyInfo = keyInfoFactory.newKeyInfo(List.of(x509Data));
        DOMSignContext signContext = new DOMSignContext(privateKey, document.getDocumentElement());
        signatureFactory.newXMLSignature(signedInfo, keyInfo).sign(signContext);
    }

    private String serialize(Document document) throws Exception {
        var transformerFactory = TransformerFactory.newInstance();
        transformerFactory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        transformerFactory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        transformerFactory.setAttribute(XMLConstants.ACCESS_EXTERNAL_STYLESHEET, "");
        var transformer = transformerFactory.newTransformer();
        transformer.setOutputProperty("encoding", "UTF-8");
        transformer.setOutputProperty("omit-xml-declaration", "no");
        StringWriter writer = new StringWriter();
        transformer.transform(new DOMSource(document), new StreamResult(writer));
        return writer.toString();
    }
}

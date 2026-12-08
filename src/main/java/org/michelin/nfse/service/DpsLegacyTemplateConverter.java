package org.michelin.nfse.service;

import org.springframework.stereotype.Component;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.xml.sax.InputSource;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.StringReader;
import java.math.BigDecimal;
import java.time.LocalDate;

@Component
public class DpsLegacyTemplateConverter {

    public DpsData converter(String xml) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            Element root = factory.newDocumentBuilder()
                    .parse(new InputSource(new StringReader(xml)))
                    .getDocumentElement();

            String document = text(root, "toma", "CPF", "");
            if (document.isBlank()) {
                document = text(root, "toma", "CNPJ", "");
            }
            String serviceValue = text(root, "vServ", "0.00");
            return new DpsData(
                    text(root, "serie", ""),
                    text(root, "nDPS", ""),
                    text(root, "prest", "CNPJ", ""),
                    document,
                    text(root, "xNome", ""),
                    text(root, "cLocEmi", ""),
                    text(root, "cTribNac", ""),
                    text(root, "xDescServ", ""),
                    new BigDecimal(serviceValue),
                    LocalDate.parse(text(root, "dCompet", LocalDate.now().toString())),
                    text(root, "opSimpNac", "3"),
                    text(root, "regApTribSN", "1"),
                    text(root, "regEspTrib", "0"),
                    text(root, "tribISSQN", "1"),
                    text(root, "tpRetISSQN", "1")
            );
        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Não foi possível converter um modelo DPS antigo. Abra e salve novamente esse modelo.",
                    exception
            );
        }
    }

    private String text(Element parent, String tag, String fallback) {
        var nodes = parent.getElementsByTagNameNS("*", tag);
        return nodes.getLength() == 0 ? fallback : nodes.item(0).getTextContent();
    }

    private String text(Element parent, String parentTag, String tag, String fallback) {
        var parents = parent.getElementsByTagNameNS("*", parentTag);
        if (parents.getLength() == 0 || !(parents.item(0) instanceof Element parentElement)) {
            return fallback;
        }
        return text(parentElement, tag, fallback);
    }
}

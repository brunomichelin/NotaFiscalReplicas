package org.michelin.nfse;

import org.junit.jupiter.api.Test;
import org.michelin.nfse.service.DpsData;
import org.michelin.nfse.service.DpsLegacyTemplateConverter;
import org.michelin.nfse.service.DpsXmlBuilderService;
import org.w3c.dom.Element;
import org.xml.sax.InputSource;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.StringReader;
import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DpsXmlBuilderServiceTests {

    private final DpsXmlBuilderService builder = new DpsXmlBuilderService();

    @Test
    void buildsEscapedDpsXmlWithGeneratedIdentifierAndFiscalFields() throws Exception {
        DpsData data = sampleData();

        String xml = builder.construir(data);
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        Element dps = factory.newDocumentBuilder()
                .parse(new InputSource(new StringReader(xml)))
                .getDocumentElement();

        assertEquals("http://www.sped.fazenda.gov.br/nfse", dps.getNamespaceURI());
        assertEquals(
                "DPS355030821234567800019900012000000000000345",
                dps.getElementsByTagNameNS("*", "infDPS").item(0)
                        .getAttributes().getNamedItem("Id").getNodeValue()
        );
        assertEquals("http://www.sped.fazenda.gov.br/nfse",
                dps.getElementsByTagNameNS("*", "infDPS").item(0).getNamespaceURI());
        assertEquals("Cliente & Filhos <Ltda>", dps.getElementsByTagNameNS("*", "xNome").item(0).getTextContent());
        assertEquals("Consultoria & suporte", dps.getElementsByTagNameNS("*", "xDescServ").item(0).getTextContent());
        assertEquals("125.50", dps.getElementsByTagNameNS("*", "vServ").item(0).getTextContent());
    }

    @Test
    void convertsPreviouslySavedXmlModelsBackToFormData() throws Exception {
        DpsData original = sampleData();
        DpsData converted = new DpsLegacyTemplateConverter().converter(builder.construir(original));

        assertEquals(original.serieDps(), converted.serieDps());
        assertEquals(original.numeroDps(), converted.numeroDps());
        assertEquals(original.cnpjPrestador(), converted.cnpjPrestador());
        assertEquals(original.documentoTomador(), converted.documentoTomador());
        assertEquals(original.nomeTomador(), converted.nomeTomador());
        assertEquals(original.valorServico(), converted.valorServico());
    }

    private DpsData sampleData() {
        return new DpsData(
                "12",
                "345",
                "12345678000199",
                "12345678901",
                "Cliente & Filhos <Ltda>",
                "3550308",
                "010101",
                "Consultoria & suporte",
                new BigDecimal("125.50"),
                LocalDate.parse("2026-12-02"),
                "3",
                "1",
                "0",
                "1",
                "1"
        );
    }
}

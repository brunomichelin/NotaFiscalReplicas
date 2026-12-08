package org.michelin.nfse.service;

import org.springframework.stereotype.Service;

import javax.xml.stream.XMLOutputFactory;
import javax.xml.stream.XMLStreamWriter;
import java.io.StringWriter;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;

@Service
public class DpsXmlBuilderService {

    private static final String NAMESPACE = "http://www.sped.fazenda.gov.br/nfse";

    public String construir(DpsData data) throws Exception {
        StringWriter output = new StringWriter();
        XMLStreamWriter xml = XMLOutputFactory.newFactory().createXMLStreamWriter(output);
        xml.writeStartDocument("UTF-8", "1.0");
        xml.setDefaultNamespace(NAMESPACE);
        xml.writeStartElement("", "DPS", NAMESPACE);
        xml.writeDefaultNamespace(NAMESPACE);
        xml.writeAttribute("versao", "1.00");
        xml.writeStartElement(NAMESPACE, "infDPS");
        xml.writeAttribute("Id", gerarId(data));
        element(xml, "tpAmb", "2");
        element(xml, "dhEmi", OffsetDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME));
        element(xml, "verAplic", "NotaFiscalReplicas-1.0");
        element(xml, "serie", data.serieDps());
        element(xml, "nDPS", data.numeroDps());
        element(xml, "dCompet", data.dataCompetencia().toString());
        element(xml, "tpEmit", "1");
        element(xml, "cLocEmi", data.codigoMunicipioIbge());

        xml.writeStartElement(NAMESPACE, "prest");
        xml.writeStartElement(NAMESPACE, "CNPJ");
        xml.writeCharacters(data.cnpjPrestador());
        xml.writeEndElement();
        xml.writeStartElement(NAMESPACE, "regTrib");
        element(xml, "opSimpNac", data.opcaoSimplesNacional());
        element(xml, "regApTribSN", data.regimeApuracaoSimples());
        element(xml, "regEspTrib", data.regimeEspecialTributacao());
        xml.writeEndElement();
        xml.writeEndElement();

        xml.writeStartElement(NAMESPACE, "toma");
        xml.writeStartElement(NAMESPACE, data.documentoTomador().length() == 11 ? "CPF" : "CNPJ");
        xml.writeCharacters(data.documentoTomador());
        xml.writeEndElement();
        element(xml, "xNome", data.nomeTomador());
        xml.writeEndElement();

        xml.writeStartElement(NAMESPACE, "serv");
        xml.writeStartElement(NAMESPACE, "locPrest");
        element(xml, "cLocPrestacao", data.codigoMunicipioIbge());
        xml.writeEndElement();
        xml.writeStartElement(NAMESPACE, "cServ");
        element(xml, "cTribNac", data.codigoTributacaoNacional());
        element(xml, "xDescServ", data.descricaoServico());
        xml.writeEndElement();
        xml.writeEndElement();

        xml.writeStartElement(NAMESPACE, "valores");
        xml.writeStartElement(NAMESPACE, "vServPrest");
        element(xml, "vServ", data.valorServico().setScale(2, RoundingMode.UNNECESSARY).toPlainString());
        xml.writeEndElement();
        xml.writeStartElement(NAMESPACE, "trib");
        xml.writeStartElement(NAMESPACE, "tribMun");
        element(xml, "tribISSQN", data.situacaoIssqn());
        element(xml, "tpRetISSQN", data.retencaoIssqn());
        xml.writeEndElement();
        xml.writeEndElement();
        xml.writeEndElement();

        xml.writeEndElement();
        xml.writeEndElement();
        xml.writeEndDocument();
        xml.close();
        return output.toString();
    }

    private String gerarId(DpsData data) {
        return "DPS" + data.codigoMunicipioIbge() + "2" + data.cnpjPrestador()
                + String.format("%05d", Integer.parseInt(data.serieDps()))
                + String.format("%015d", Long.parseLong(data.numeroDps()));
    }

    private void element(XMLStreamWriter xml, String name, String value) throws Exception {
        xml.writeStartElement(NAMESPACE, name);
        xml.writeCharacters(value);
        xml.writeEndElement();
    }
}

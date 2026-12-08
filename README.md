# Nota Fiscal Replicas

Aplicação Spring Boot + Angular para validar, assinar e enviar uma DPS à API da NFS-e Nacional. O backend usa o ambiente de Produção Restrita por padrão.

## Pré-requisitos

- Java 21 ou superior e Maven 3.9+
- Node.js 20.19+ e npm
- Certificado A1 PKCS#12 (`.pfx`/`.p12`) e os XSDs oficiais da versão da DPS que será enviada

## Backend

Configure as variáveis de ambiente antes de iniciar. Certificado, senha e XSDs não devem ser adicionados ao controle de versão.

| Variável | Padrão / exemplo |
| --- | --- |
| `NFSE_API_URL` | `https://sefin.producaorestrita.nfse.gov.br/SefinNacional` |
| `NFSE_CERTIFICATE_PATH` | Caminho local para o certificado A1 |
| `NFSE_CERTIFICATE_PASSWORD` | Senha do certificado A1 |
| `NFSE_DPS_SCHEMA_PATH` | Caminho para o XSD principal da DPS |
| `NFSE_CORS_ALLOWED_ORIGIN` | `http://localhost:4200` |
| `NFSE_DATABASE_URL` | `jdbc:h2:file:./nfse-data;DB_CLOSE_ON_EXIT=FALSE` |
| `NFSE_DATABASE_USERNAME` | `sa` |
| `NFSE_DATABASE_PASSWORD` | vazio |
| `SERVER_PORT` | `8080` |

No PowerShell:

```powershell
$env:NFSE_CERTIFICATE_PATH = "C:\certificados\empresa.pfx"
$env:NFSE_CERTIFICATE_PASSWORD = "senha"
$env:NFSE_DPS_SCHEMA_PATH = "C:\schemas\DPS_v1.00.xsd"
mvn spring-boot:run
```

O XSD principal deve ficar junto dos demais XSDs que ele importa, para que as referências relativas locais possam ser resolvidas. O endpoint `GET /api/v1/nfse/status` informa se a configuração está pronta. O endpoint `POST /api/v1/nfse/emitir` recebe os campos de prestador, tomador, serviço, competência, valor e tributação; o backend monta o XML da DPS, valida contra o XSD, assina o elemento `infDPS`, comprime o documento e chama `POST /nfse` na Sefin.

## Frontend

```powershell
cd frontend
npm install
npm start
```

A interface fica em `http://localhost:4200` e usa o proxy de desenvolvimento para o backend em `http://localhost:8080`.

## API

- `GET /api/v1/nfse/status` — estado da configuração e dependências pendentes.
- `POST /api/v1/nfse/emitir` — recebe o XML da DPS e retorna os dados e XML autorizado, ou um erro estruturado.

O certificado nunca é enviado ao navegador. A emissão só é habilitada quando o endpoint de estado confirma certificado válido, schema compilável e URL HTTPS configurada.

## Modelos reutilizáveis

A aplicação permite salvar uma DPS com um nome, carregá-la novamente para preencher o formulário e excluir modelos. Os modelos ficam em um banco H2 persistente no backend (`nfse-data.mv.db` por padrão), compartilhado pelos clientes que acessarem a mesma instância. Faça backup desse arquivo; para produção multi-instância, configure um banco de dados compartilhado por `NFSE_DATABASE_URL`.

Uma DPS carregada é apenas um ponto de partida. Atualize os dados variáveis — especialmente identificador, número e data — antes de cada emissão; o sistema não reemite automaticamente uma nota autorizada nem clona uma NFS-e existente.

Modelos criados na versão anterior, que guardava o XML diretamente, são convertidos em campos ao serem carregados. Revise os valores tributários e os dados da nota antes de reutilizá-los.

Os endpoints de modelos ainda não têm autenticação: execute o backend apenas em rede confiável até configurar controle de acesso.

Endpoints: `GET /api/v1/nfse/modelos`, `POST /api/v1/nfse/modelos` (JSON `{ "name": "...", "data": { ...campos da DPS } }`) e `DELETE /api/v1/nfse/modelos/{id}`.

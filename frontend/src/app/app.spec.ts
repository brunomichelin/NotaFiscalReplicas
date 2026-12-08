import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { App } from './app';

const sampleData = {
  serieDps: '1',
  numeroDps: '1',
  cnpjPrestador: '12345678000199',
  documentoTomador: '12345678901',
  nomeTomador: 'Cliente',
  codigoMunicipioIbge: '3550308',
  codigoTributacaoNacional: '010101',
  descricaoServico: 'Consultoria',
  valorServico: 100,
  dataCompetencia: '2026-12-02',
  opcaoSimplesNacional: '3',
  regimeApuracaoSimples: '1',
  regimeEspecialTributacao: '0',
  situacaoIssqn: '1',
  retencaoIssqn: '1',
};

describe('App', () => {
  let httpTesting: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
    httpTesting = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpTesting.verify());

  it('shows the DPS emission screen and current integration status', async () => {
    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();
    httpTesting.expectOne('/api/v1/nfse/status').flush({
      ready: false,
      requirements: ['Arquivo do certificado A1 (.pfx/.p12)'],
    });
    httpTesting.expectOne('/api/v1/nfse/modelos').flush([
      {
        id: 'template-1',
        name: 'Serviço mensal',
        data: sampleData,
        createdAt: '2026-12-02T00:00:00Z',
      },
    ]);
    await fixture.whenStable();
    fixture.detectChanges();

    const element = fixture.nativeElement as HTMLElement;
    expect(element.querySelector('h1')?.textContent).toContain('Emitir NFS-e');
    expect(element.textContent).toContain('Arquivo do certificado A1');
    expect(element.textContent).toContain('Serviço mensal');

    element.querySelector<HTMLButtonElement>('.template-use')?.click();
    fixture.detectChanges();
    expect(element.querySelector<HTMLInputElement>('#cnpj-prestador')?.value).toBe(sampleData.cnpjPrestador);
  });

  it('saves the current DPS as a reusable model', async () => {
    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();
    httpTesting.expectOne('/api/v1/nfse/status').flush({ ready: false, requirements: [] });
    httpTesting.expectOne('/api/v1/nfse/modelos').flush([]);
    await fixture.whenStable();
    fixture.detectChanges();

    const element = fixture.nativeElement as HTMLElement;
    const cnpjInput = element.querySelector<HTMLInputElement>('#cnpj-prestador')!;
    cnpjInput.value = sampleData.cnpjPrestador;
    cnpjInput.dispatchEvent(new Event('input'));
    const docInput = element.querySelector<HTMLInputElement>('#documento-tomador')!;
    docInput.value = sampleData.documentoTomador;
    docInput.dispatchEvent(new Event('input'));
    const nameCustomerInput = element.querySelector<HTMLInputElement>('#nome-tomador')!;
    nameCustomerInput.value = sampleData.nomeTomador;
    nameCustomerInput.dispatchEvent(new Event('input'));
    const cityInput = element.querySelector<HTMLInputElement>('#municipio')!;
    cityInput.value = sampleData.codigoMunicipioIbge;
    cityInput.dispatchEvent(new Event('input'));
    const serviceCodeInput = element.querySelector<HTMLInputElement>('#codigo-tributacao')!;
    serviceCodeInput.value = sampleData.codigoTributacaoNacional;
    serviceCodeInput.dispatchEvent(new Event('input'));
    const descriptionInput = element.querySelector<HTMLTextAreaElement>('#descricao-servico')!;
    descriptionInput.value = sampleData.descricaoServico;
    descriptionInput.dispatchEvent(new Event('input'));
    const amountInput = element.querySelector<HTMLInputElement>('#valor-servico')!;
    amountInput.value = '100.00';
    amountInput.dispatchEvent(new Event('input'));
    const nameInput = element.querySelector<HTMLInputElement>('#template-name')!;
    nameInput.value = 'Serviço mensal';
    nameInput.dispatchEvent(new Event('input'));
    fixture.detectChanges();

    element.querySelector<HTMLButtonElement>('.secondary-button')?.click();
    const request = httpTesting.expectOne('/api/v1/nfse/modelos');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({
      name: 'Serviço mensal',
      data: sampleData,
    });
    request.flush({
      id: 'template-2',
      name: 'Serviço mensal',
      data: sampleData,
      createdAt: '2026-12-02T00:00:00Z',
    });
    await fixture.whenStable();
    fixture.detectChanges();
    expect(element.textContent).toContain('Serviço mensal');
  });
});

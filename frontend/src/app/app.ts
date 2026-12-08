import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { finalize } from 'rxjs';
import { DpsData, EmissionResult, NfseApiService, NfseReadiness, NfseTemplate } from './nfse-api.service';

const required = [Validators.required];
const digits = (length: number) => [Validators.required, Validators.pattern(`^\\d{${length}}$`)];
const today = new Date();
const todayLocal = `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, '0')}-${String(today.getDate()).padStart(2, '0')}`;

@Component({
  selector: 'app-root',
  imports: [ReactiveFormsModule],
  templateUrl: './app.html',
  styleUrl: './app.scss',
})
export class App implements OnInit {
  private readonly api = inject(NfseApiService);

  protected readonly readiness = signal<NfseReadiness | null>(null);
  protected readonly checkingStatus = signal(true);
  protected readonly submitting = signal(false);
  protected readonly errorMessage = signal('');
  protected readonly result = signal<EmissionResult | null>(null);
  protected readonly templates = signal<NfseTemplate[]>([]);
  protected readonly savingTemplate = signal(false);
  protected readonly templateName = new FormControl('', {
    nonNullable: true,
    validators: [Validators.required, Validators.maxLength(100)],
  });
  protected readonly form = new FormGroup({
    serieDps: new FormControl('1', { nonNullable: true, validators: [Validators.required, Validators.pattern(/^\d{1,5}$/)] }),
    numeroDps: new FormControl('1', { nonNullable: true, validators: [Validators.required, Validators.pattern(/^[1-9]\d{0,14}$/)] }),
    cnpjPrestador: new FormControl('', { nonNullable: true, validators: digits(14) }),
    documentoTomador: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.pattern(/^(\d{11}|\d{14})$/)] }),
    nomeTomador: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(150)] }),
    codigoMunicipioIbge: new FormControl('', { nonNullable: true, validators: digits(7) }),
    codigoTributacaoNacional: new FormControl('', { nonNullable: true, validators: digits(6) }),
    descricaoServico: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(2000)] }),
    valorServico: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.pattern(/^\d{1,13}([.,]\d{1,2})?$/), Validators.min(0.01)] }),
    dataCompetencia: new FormControl(todayLocal, { nonNullable: true, validators: required }),
    opcaoSimplesNacional: new FormControl('3', { nonNullable: true, validators: required }),
    regimeApuracaoSimples: new FormControl('1', { nonNullable: true, validators: required }),
    regimeEspecialTributacao: new FormControl('0', { nonNullable: true, validators: required }),
    situacaoIssqn: new FormControl('1', { nonNullable: true, validators: required }),
    retencaoIssqn: new FormControl('1', { nonNullable: true, validators: required }),
  });

  ngOnInit(): void {
    this.carregarStatus();
    this.carregarModelos();
  }

  protected carregarModelos(): void {
    this.api.listarModelos().subscribe({
      next: (templates) => this.templates.set(templates),
      error: () => this.errorMessage.set('Não foi possível carregar os modelos salvos.'),
    });
  }

  protected salvarModelo(): void {
    if (this.templateName.invalid || this.form.invalid || this.savingTemplate()) {
      this.templateName.markAsTouched();
      this.form.markAllAsTouched();
      return;
    }

    this.savingTemplate.set(true);
    this.errorMessage.set('');
    this.api
      .salvarModelo(this.templateName.getRawValue(), this.getData())
      .pipe(finalize(() => this.savingTemplate.set(false)))
      .subscribe({
        next: (template) => {
          this.templates.update((templates) => [...templates, template].sort((a, b) => a.name.localeCompare(b.name)));
          this.templateName.reset();
        },
        error: (error: HttpErrorResponse) => {
          this.errorMessage.set(
            typeof error.error?.detail === 'string'
              ? error.error.detail
              : 'Não foi possível salvar o modelo.',
          );
        },
      });
  }

  protected usarModelo(template: NfseTemplate): void {
    this.form.patchValue({
      ...template.data,
      valorServico: String(template.data.valorServico),
    });
    this.form.markAsPristine();
    this.form.markAsUntouched();
    this.result.set(null);
  }

  protected excluirModelo(template: NfseTemplate): void {
    if (!window.confirm(`Excluir o modelo "${template.name}"?`)) {
      return;
    }
    this.api.excluirModelo(template.id).subscribe({
      next: () => this.templates.update((templates) => templates.filter((item) => item.id !== template.id)),
      error: () => this.errorMessage.set('Não foi possível excluir o modelo.'),
    });
  }

  protected carregarStatus(): void {
    this.checkingStatus.set(true);
    this.api
      .status()
      .pipe(finalize(() => this.checkingStatus.set(false)))
      .subscribe({
        next: (status) => this.readiness.set(status),
        error: () => {
          this.readiness.set(null);
          this.errorMessage.set('Não foi possível conectar à API local.');
        },
      });
  }

  protected emitir(): void {
    if (this.form.invalid || !this.readiness()?.ready || this.submitting()) {
      this.form.markAllAsTouched();
      return;
    }

    this.errorMessage.set('');
    this.result.set(null);
    this.submitting.set(true);
    this.api
      .emitir(this.getData())
      .pipe(finalize(() => this.submitting.set(false)))
      .subscribe({
        next: (result) => this.result.set(result),
        error: (error: HttpErrorResponse) => {
          const detail = error.error?.detail;
          this.errorMessage.set(
            typeof detail === 'string'
              ? detail
              : 'A emissão falhou. Confira os dados e a resposta da Sefin.',
          );
        },
      });
  }

  private getData(): DpsData {
    const data = this.form.getRawValue();
    return {
      ...data,
      valorServico: Number(data.valorServico.replace(',', '.')),
    };
  }
}

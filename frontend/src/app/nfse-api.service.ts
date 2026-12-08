import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

export interface NfseReadiness {
  ready: boolean;
  requirements: string[];
}

export interface EmissionResult {
  chaveAcesso: string | null;
  idDps: string | null;
  dataHoraProcessamento: string | null;
  xmlAutorizado: string;
}

export interface DpsData {
  serieDps: string;
  numeroDps: string;
  cnpjPrestador: string;
  documentoTomador: string;
  nomeTomador: string;
  codigoMunicipioIbge: string;
  codigoTributacaoNacional: string;
  descricaoServico: string;
  valorServico: number;
  dataCompetencia: string;
  opcaoSimplesNacional: string;
  regimeApuracaoSimples: string;
  regimeEspecialTributacao: string;
  situacaoIssqn: string;
  retencaoIssqn: string;
}

export interface NfseTemplate {
  id: string;
  name: string;
  data: DpsData;
  createdAt: string;
}

@Injectable({ providedIn: 'root' })
export class NfseApiService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = '/api/v1/nfse';

  status(): Observable<NfseReadiness> {
    return this.http.get<NfseReadiness>(`${this.apiUrl}/status`);
  }

  emitir(data: DpsData): Observable<EmissionResult> {
    return this.http.post<EmissionResult>(`${this.apiUrl}/emitir`, data);
  }

  listarModelos(): Observable<NfseTemplate[]> {
    return this.http.get<NfseTemplate[]>(`${this.apiUrl}/modelos`);
  }

  salvarModelo(name: string, data: DpsData): Observable<NfseTemplate> {
    return this.http.post<NfseTemplate>(`${this.apiUrl}/modelos`, { name, data });
  }

  excluirModelo(id: string): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/modelos/${id}`);
  }
}

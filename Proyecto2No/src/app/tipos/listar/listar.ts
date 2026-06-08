import { ChangeDetectorRef, Component, OnInit } from '@angular/core';
import { Router, RouterOutlet } from '@angular/router';
import { ServiceTipos } from '../../Service/service-tipos';
import { CommonModule } from '@angular/common';
import { Tipos } from '../../modelo/tipos';

@Component({
  selector: 'app-listar',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './listar.html',
  styleUrl: './listar.css',
})
export class Listartipos implements OnInit {
  Tipos2: Tipos[] = [];

  constructor(
    private service: ServiceTipos,
    private router: Router,
    private cdr: ChangeDetectorRef,
  ) {}

  ngOnInit() {
  this.ListarTipos();
  }

  ListarTipos() {
    this.service.getTipos().subscribe((data) => {
      this.Tipos2 = data;
      this.cdr.detectChanges();
    });
  }

  NuevoTipos() {
    this.router.navigate(['tipos/add']);
  }

  DeteleTipos(tipos: Tipos) {
    const confirmacion = window.confirm(`¿Eliminar "${tipos.nombreTipo}"?`);
    if (!confirmacion) return;

    this.service.deleteTipos(tipos).subscribe({
      next: () => {
        this.ListarTipos();
        alert('Producto eliminado');
      },
      error: (err) => {
        console.error('Error al eliminar:', err);
        alert('No se pudo eliminar el producto');
      },
    });
  }



   EditarTipos(tipos: Tipos): void {
      localStorage.setItem('idTipo', tipos.idTipo.toString());
      this.router.navigate(['tipos/edit']);
    }
}

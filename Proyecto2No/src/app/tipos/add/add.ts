import { CommonModule } from '@angular/common';
import { Component } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Tipos } from '../../modelo/tipos';
import { Router } from '@angular/router';
import { ServiceTipos } from '../../Service/service-tipos';

@Component({
  selector: 'app-add',
  imports: [CommonModule, FormsModule],
  templateUrl: './add.html',
  styleUrl: './add.css',
})
export class AddTipos {
  Tipos: Tipos = new Tipos();

  constructor(
    private service: ServiceTipos,
    private router: Router,
  ) {}

  GuardarTipos() {
    if (!this.Tipos.nombreTipo) {
      alert('Complete todos los campos');
      return;
    }
    this.service.createTipos(this.Tipos).subscribe({
      next: () => {
        alert('Se agregó con éxito');
        this.ListarTipos();
      },
      error: (err) => console.error('Error al guardar:', err),
    });
  }

  ListarTipos() {
    this.router.navigate(['/tipos/listar']);
  }
}

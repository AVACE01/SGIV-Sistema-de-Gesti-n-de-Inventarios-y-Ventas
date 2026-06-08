import { ChangeDetectorRef, Component, OnInit } from '@angular/core';
import { Tipos } from '../../modelo/tipos';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ServiceTipos } from '../../Service/service-tipos';
import { Router } from '@angular/router';

@Component({
  selector: 'app-edit',
  imports: [CommonModule, FormsModule],
  templateUrl: './edit.html',
  styleUrl: './edit.css',
})
export class EditTipos implements OnInit {
  Tipos2: Tipos = new Tipos();

  constructor(
    private service: ServiceTipos,
    private router: Router,
    private cdr: ChangeDetectorRef,
  ) {}

  ngOnInit(): void {
    this.EditarTipos();
  }

  EditarTipos() {
    const idTipow = localStorage.getItem('idTipo');
    if (!idTipow) {
      alert('No se encontró el tipo a editar');
      this.ListarTipos();
      return;
    }
    const idTipo = +idTipow;
    if (isNaN(idTipo)) {
      alert('ID inválido');
      this.ListarTipos();
      return;
    }

    this.service.getTiposId(idTipo).subscribe({
      next: (data: any) => {
        console.log('Datos recibidos:', data);

        let id = data.idTipo ?? data.id ?? data.id_tipo;
        let nombre = data.nombreTipo ?? data.nombre ?? data.nombre_tipo;

        this.Tipos2 = { idTipo: id, nombreTipo: nombre };
        this.cdr.detectChanges();
      },
      error: (err) => {
        console.error('Error al cargar:', err);
        alert('No se pudo cargar el tipo');
        this.ListarTipos();
      },
    });
  }

  ActualizarTipos() {
    if (!this.Tipos2.nombreTipo) {
      alert('Complete todos los campos');
      return;
    }
    this.service.editTipos(this.Tipos2).subscribe({
      next: () => {
        alert('Se actualizó con éxito');
        this.ListarTipos();
      },
      error: (err) => {
        console.error('Error al actualizar:', err);
        alert('No se pudo actualizar el producto');
      },
    });
  }

  ListarTipos() {
    this.router.navigate(['/tipos/listar']);
  }
}

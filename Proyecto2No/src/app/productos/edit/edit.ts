import { ChangeDetectorRef, Component, OnInit } from '@angular/core';
import { Service } from '../../Service/service';
import { Router } from '@angular/router';
import { Producto } from '../../modelo/productos';
import { Tipos } from '../../modelo/tipos';
import { ServiceTipos } from '../../Service/service-tipos';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';

@Component({
  selector: 'app-edit',
  imports: [CommonModule, FormsModule],
  standalone: true,
  templateUrl: './edit.html',
  styleUrl: './edit.css',
})
export class Edit implements OnInit {
  Productos2: Producto = new Producto();

  tipoIdSeleccionado: number | null = null;

  tipos: Tipos[] = [];
  constructor(
    private service: Service,
    private router: Router,
    private serviceTipos: ServiceTipos,
    private cdr: ChangeDetectorRef,
  ) {}

  ngOnInit() {
    this.serviceTipos.getTipos().subscribe((data) => {
      this.tipos = data;
      this.cdr.detectChanges();
    });

    this.Editar();
  }

  Editar() {
    const idProductoRaw = localStorage.getItem('idProducto');
    if (!idProductoRaw) {
      alert('No se encontró el producto a editar');
      this.router.navigate(['listar']);
      return;
    }
    const idProducto = +idProductoRaw;
    if (isNaN(idProducto)) {
      alert('ID de producto inválido');
        this.Listar();
      return;
    }
    this.service.getProductoId(idProducto).subscribe({
      next: (data) => {
        this.Productos2 = data;
      },
      error: (err) => {
        console.error('Error al cargar producto:', err);
        alert('No se pudo cargar el producto');
        this.Listar();
      },
    });
  }

  Actualizar() {
    if (!this.Productos2.nombre || !this.Productos2.cantidad || !this.Productos2.idTipo) {
      alert('Complete todos los campos');
      return;
    }
    this.service.editProducto(this.Productos2).subscribe({
      next: () => {
        alert('Se actualizó con éxito');
        this.Listar();
      },
      error: (err) => {
        console.error('Error al actualizar:', err);
        alert('No se pudo actualizar el producto');
      },
    });
  }

  Listar() {
    this.router.navigate(['listar']);
  }

  compararTipos(tipo1: Tipos, tipo2: Tipos): boolean {
    return tipo1 && tipo2 ? tipo1.idTipo === tipo2.idTipo : tipo1 === tipo2;
  }
}

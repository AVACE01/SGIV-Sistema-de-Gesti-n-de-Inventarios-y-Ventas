import { ChangeDetectionStrategy, Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { Producto } from '../../modelo/productos';
import { Tipos } from '../../modelo/tipos';
import { Service } from '../../Service/service';
import { ServiceTipos } from '../../Service/service-tipos';
import { Alert } from '../../Service/alert';
import { mensajeDeError } from '../../interceptors/error.interceptor';

@Component({
  selector: 'app-edit',
  imports: [FormsModule],
  standalone: true,
  templateUrl: './edit.html',
  styleUrl: './edit.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class Edit implements OnInit {
  private readonly service = inject(Service);
  private readonly router = inject(Router);
  private readonly serviceTipos = inject(ServiceTipos);
  private readonly alertService = inject(Alert);

  readonly Productos2 = signal<Producto>(new Producto());
  readonly tipos = signal<Tipos[]>([]);
  readonly guardando = signal(false);
  readonly errorCarga = signal('');

  ngOnInit(): void {
    this.serviceTipos.getTipos().subscribe({
      next: (data) => {
        this.tipos.set(data);
      },
      error: (err) => {
        this.errorCarga.set(mensajeDeError(err, 'No se pudieron cargar los tipos de producto.'));
      },
    });

    this.Editar();
  }

  actualizarNombre(valor: string): void {
    this.Productos2.update((p) => ({ ...p, nombre: valor }));
  }

  actualizarCantidad(valor: number): void {
    this.Productos2.update((p) => ({ ...p, cantidad: valor }));
  }

  actualizarPrecio(valor: number): void {
    this.Productos2.update((p) => ({ ...p, precio: valor }));
  }

  actualizarTipo(tipo: Tipos | null): void {
    this.Productos2.update((p) => ({ ...p, idTipo: tipo }));
  }

  Editar(): void {
    const idProductoRaw = localStorage.getItem('idProducto');
    if (!idProductoRaw) {
      this.alertService.warning('No se encontró el producto a editar');
      this.router.navigate(['listar']);
      return;
    }
    const idProducto = +idProductoRaw;
    if (isNaN(idProducto)) {
      this.alertService.warning('ID de producto inválido');
      this.Listar();
      return;
    }
    this.service.getProductoId(idProducto).subscribe({
      next: (data) => {
        this.Productos2.set(data);
      },
      error: (err) => {
        this.alertService.error(mensajeDeError(err, 'No se pudo cargar el producto'));
        this.Listar();
      },
    });
  }

  Actualizar(): void {
    if (this.guardando()) {
      return;
    }
    const producto: Producto = {
      ...this.Productos2(),
      nombre: (this.Productos2().nombre || '').trim(),
    };
    this.Productos2.set(producto);

    if (
      !producto.nombre ||
      !producto.cantidad ||
      producto.precio === null ||
      producto.precio === undefined ||
      !producto.idTipo
    ) {
      this.alertService.warning('Complete todos los campos');
      return;
    }
    if (producto.nombre.length > 40) {
      this.alertService.warning('El nombre del producto no puede superar los 40 caracteres');
      return;
    }
    this.guardando.set(true);
    this.service.editProducto(producto).subscribe({
      next: () => {
        this.guardando.set(false);
        this.alertService.success('Se actualizó con éxito');
        this.Listar();
      },
      error: (err) => {
        this.guardando.set(false);
        this.alertService.error(mensajeDeError(err, 'No se pudo actualizar el producto'));
      },
    });
  }

  Listar(): void {
    this.router.navigate(['listar']);
  }

  compararTipos(tipo1: Tipos | null, tipo2: Tipos | null): boolean {
    return tipo1 && tipo2 ? tipo1.idTipo === tipo2.idTipo : tipo1 === tipo2;
  }
}

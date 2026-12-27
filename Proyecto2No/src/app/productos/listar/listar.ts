import { DecimalPipe } from '@angular/common';
import {
  ChangeDetectionStrategy,
  Component,
  OnInit,
  computed,
  inject,
  signal,
} from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterOutlet } from '@angular/router';
import { Producto } from '../../modelo/productos';
import { Service } from '../../Service/service';
import { ConfirmModalComponent } from '../../shared/confirm-modal/confirm-modal.component';
import { Alert } from '../../Service/alert';

@Component({
  selector: 'app-listar',
  imports: [DecimalPipe, RouterOutlet, ConfirmModalComponent, FormsModule],
  standalone: true,
  templateUrl: './listar.html',
  styleUrl: './listar.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class Listar implements OnInit {
  private readonly service = inject(Service);
  private readonly router = inject(Router);
  private readonly alertService = inject(Alert);

  readonly Productos2 = signal<Producto[]>([]);
  readonly filtroTexto = signal('');
  readonly cargando = signal(false);
  readonly errorCarga = signal('');

  // Control del diálogo modal
  readonly mostrarModalEliminar = signal(false);
  readonly productoAEliminar = signal<Producto | null>(null);

  readonly productosFiltrados = computed(() => {
    const productos = this.Productos2();
    const texto = this.filtroTexto();
    if (!texto || texto.trim() === '') {
      return productos;
    }
    const txt = texto.toLowerCase().trim();
    return productos.filter(
      (p) =>
        (p.nombre && p.nombre.toLowerCase().includes(txt)) ||
        (p.idTipo?.nombreTipo && p.idTipo.nombreTipo.toLowerCase().includes(txt)),
    );
  });

  ngOnInit(): void {
    this.cargarTiposProductos();
  }

  cargarTiposProductos(): void {
    this.cargando.set(true);
    this.errorCarga.set('');
    this.service.getProducto().subscribe({
      next: (data) => {
        this.Productos2.set(data);
        this.cargando.set(false);
      },
      error: (err) => {
        this.Productos2.set([]);
        this.errorCarga.set(
          err?.mensajeUsuario || 'No se pudieron cargar los productos. Intenta nuevamente.',
        );
        this.cargando.set(false);
      },
    });
  }

  Editar(producto: Producto): void {
    localStorage.setItem('idProducto', producto.idProducto.toString());
    this.router.navigate(['edit']);
  }

  // 1. Abre el modal solicitando confirmación
  Detele(producto: Producto): void {
    this.productoAEliminar.set(producto);
    this.mostrarModalEliminar.set(true);
  }

  // 2. Al hacer clic en "Aceptar" se envía la petición HTTP
  confirmarEliminacion(): void {
    const producto = this.productoAEliminar();
    if (!producto) return;

    this.service.deleteProducto(producto).subscribe({
      next: () => {
        const nombre = producto.nombre;
        this.mostrarModalEliminar.set(false);
        this.productoAEliminar.set(null);
        this.alertService.success(`Producto "${nombre}" eliminado con éxito.`);
        this.cargarTiposProductos();
      },
      error: (err) => {
        this.mostrarModalEliminar.set(false);
        this.productoAEliminar.set(null);
        this.alertService.error(
          err?.mensajeUsuario || 'No se pudo eliminar el producto. Intenta nuevamente.',
        );
      },
    });
  }

  // 3. Al hacer clic en "Cancelar" se cancela la acción
  cancelarEliminacion(): void {
    this.mostrarModalEliminar.set(false);
    this.productoAEliminar.set(null);
  }

  Listar(): void {
    this.router.navigate(['listar']);
  }

  Nuevo(): void {
    this.router.navigate(['add']);
  }
}

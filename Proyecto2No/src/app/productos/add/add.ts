import { ChangeDetectionStrategy, Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { Producto } from '../../modelo/productos';
import { Tipos } from '../../modelo/tipos';
import { Service } from '../../Service/service';
import { ServiceTipos } from '../../Service/service-tipos';
import { Alert } from '../../Service/alert';

@Component({
  selector: 'app-add',
  standalone: true,
  imports: [FormsModule],
  templateUrl: './add.html',
  styleUrl: './add.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class Add implements OnInit {
  private readonly service = inject(Service);
  private readonly serviceTipos = inject(ServiceTipos);
  private readonly router = inject(Router);
  private readonly alertService = inject(Alert);

  readonly producto = signal<Producto>({
    idProducto: 0,
    nombre: '',
    cantidad: 0,
    precio: 0,
    idTipo: null,
  });

  readonly tipos = signal<Tipos[]>([]);

  ngOnInit(): void {
    this.serviceTipos.getTipos().subscribe((data) => {
      this.tipos.set(data);
    });
  }

  actualizarNombre(valor: string): void {
    this.producto.update((p) => ({ ...p, nombre: valor }));
  }

  actualizarCantidad(valor: number): void {
    this.producto.update((p) => ({ ...p, cantidad: valor }));
  }

  actualizarPrecio(valor: number): void {
    this.producto.update((p) => ({ ...p, precio: valor }));
  }

  actualizarTipo(tipo: Tipos | null): void {
    this.producto.update((p) => ({ ...p, idTipo: tipo }));
  }

  Guardar(): void {
    const producto: Producto = {
      ...this.producto(),
      nombre: (this.producto().nombre || '').trim(),
    };
    this.producto.set(producto);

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
    this.service.createProducto(producto).subscribe({
      next: () => {
        this.alertService.success('Se agregó con éxito');
        this.Listar();
      },
      error: (err) => {
        console.error('Error al guardar:', err);
        this.alertService.error('No se pudo guardar el producto');
      },
    });
  }

  Listar(): void {
    this.router.navigate(['listar']);
  }
}

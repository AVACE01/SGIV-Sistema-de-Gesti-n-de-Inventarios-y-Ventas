import { DatePipe, DecimalPipe, NgClass } from '@angular/common';
import {
  ChangeDetectionStrategy,
  Component,
  OnDestroy,
  OnInit,
  computed,
  inject,
  signal,
} from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Producto } from '../modelo/productos';
import { Venta, VentaDetalleItem, VentaRequest } from '../modelo/venta';
import { mensajeDeError } from '../interceptors/error.interceptor';
import { AuthService } from '../Service/auth.service';
import { Service } from '../Service/service';
import { ServiceVentasService } from '../Service/service-ventas.service';
import { Alert } from '../Service/alert';

@Component({
  selector: 'app-ventas',
  standalone: true,
  imports: [DatePipe, DecimalPipe, NgClass, FormsModule],
  templateUrl: './ventas.component.html',
  styleUrls: ['./ventas.component.css'],
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class VentasComponent implements OnInit, OnDestroy {
  private readonly serviceProductos = inject(Service);
  private readonly serviceVentas = inject(ServiceVentasService);
  private readonly authService = inject(AuthService);
  private readonly alertService = inject(Alert);

  // 1. Catálogo de productos disponibles
  readonly productos = signal<Producto[]>([]);
  readonly cargandoProductos = signal(false);
  readonly errorProductos = signal('');
  readonly filtroTexto = signal('');

  // Cantidades a vender por producto (input en la tabla)
  readonly cantidadesSeleccion = signal<Record<number, number>>({});

  // 2. Tabla de productos agregados a la venta actual
  readonly productosVenta = signal<VentaDetalleItem[]>([]);

  // 3. Fecha de registro automática en tiempo real
  readonly fechaActual = signal<Date>(new Date());
  private timerReloj: ReturnType<typeof setInterval> | null = null;

  // 4. Historial de ventas
  readonly ventas = signal<Venta[]>([]);
  readonly cargandoVentas = signal(false);
  readonly errorVentas = signal('');
  readonly ventaDetalleModal = signal<Venta | null>(null);
  readonly filtroHistorial = signal('');

  // Estados UI
  readonly guardando = signal(false);

  // Filtro de productos en tiempo real por buscador
  readonly productosFiltrados = computed(() => {
    const productos = this.productos();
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

  // Total acumulado de la venta actual
  readonly totalVenta = computed(() =>
    this.productosVenta().reduce((acc, item) => acc + item.subtotal, 0),
  );

  readonly ventasFiltradas = computed(() => {
    const ventas = this.ventas();
    const texto = this.filtroHistorial();
    if (!texto || texto.trim() === '') {
      return ventas;
    }
    const txt = texto.toLowerCase().trim();
    return ventas.filter(
      (v) =>
        (v.id && v.id.toString().includes(txt)) ||
        (v.fechaRegistro && v.fechaRegistro.toLowerCase().includes(txt)),
    );
  });

  ngOnInit(): void {
    this.cargarProductos();
    this.cargarHistorialVentas();

    // Actualización del reloj en vivo cada segundo
    this.timerReloj = setInterval(() => {
      this.fechaActual.set(new Date());
    }, 1000);
  }

  ngOnDestroy(): void {
    if (this.timerReloj) {
      clearInterval(this.timerReloj);
    }
  }

  // Cargar productos del inventario existente
  cargarProductos(): void {
    this.cargandoProductos.set(true);
    this.errorProductos.set('');
    this.serviceProductos.getProducto().subscribe({
      next: (data) => {
        const productos = data || [];
        this.productos.set(productos);
        // Inicializar cantidades por defecto en 1 para cada producto
        const cantidades: Record<number, number> = {};
        productos.forEach((p) => {
          cantidades[p.idProducto] = 1;
        });
        this.cantidadesSeleccion.set(cantidades);
        this.cargandoProductos.set(false);
      },
      error: (err) => {
        this.productos.set([]);
        this.errorProductos.set(
          mensajeDeError(err, 'No se pudieron cargar los productos disponibles.'),
        );
        this.cargandoProductos.set(false);
      },
    });
  }

  actualizarCantidad(idProducto: number, valor: number): void {
    this.cantidadesSeleccion.update((cantidades) => ({
      ...cantidades,
      [idProducto]: valor,
    }));
  }

  // Agregar un único producto desde la tabla (botón por fila)
  agregarProductoIndividual(prod: Producto): void {
    const cantidad = Number(this.cantidadesSeleccion()[prod.idProducto] || 1);
    this.agregarItem(prod, cantidad);
  }

  // Lógica central para sumar producto al detalle de venta con validación de stock
  private agregarItem(prod: Producto, cantidad: number, alertarExito = true): boolean {
    if (cantidad <= 0) {
      this.mostrarAlerta(`La cantidad para "${prod.nombre}" debe ser mayor a 0.`, 'warning');
      return false;
    }

    const stock = Number(prod.cantidad || 0);
    if (stock <= 0) {
      this.mostrarAlerta(`El producto "${prod.nombre}" está agotado.`, 'danger');
      return false;
    }

    const precio = Number(prod.precio || 0);
    const itemExistente = this.productosVenta().find((item) => item.idProducto === prod.idProducto);
    const cantidadPrevia = itemExistente ? itemExistente.cantidad : 0;
    const totalSolicitado = cantidadPrevia + cantidad;

    if (totalSolicitado > stock) {
      this.mostrarAlerta(
        `Stock insuficiente para "${prod.nombre}". Disponible: ${stock}, Ya en venta: ${cantidadPrevia}`,
        'warning',
      );
      return false;
    }

    if (itemExistente) {
      this.productosVenta.update((items) =>
        items.map((item) =>
          item.idProducto === prod.idProducto
            ? { ...item, cantidad: totalSolicitado, subtotal: totalSolicitado * item.precio }
            : item,
        ),
      );
    } else {
      this.productosVenta.update((items) => [
        ...items,
        {
          idProducto: prod.idProducto,
          nombre: prod.nombre,
          precio: precio,
          cantidad: cantidad,
          stockDisponible: stock,
          subtotal: precio * cantidad,
        },
      ]);
    }

    if (alertarExito) {
      this.mostrarAlerta(`"${prod.nombre}" (${cantidad} uds.) agregado a la venta.`, 'success');
    }

    return true;
  }

  // Quitar producto de la tabla de venta
  quitarProducto(index: number): void {
    this.productosVenta.update((items) => items.filter((_, i) => i !== index));
  }

  // Guardar y confirmar venta en la base de datos
  guardarVenta(): void {
    if (this.productosVenta().length === 0) {
      this.mostrarAlerta('No hay productos agregados en la venta actual.', 'warning');
      return;
    }

    // Obtener id_usuario silenciosamente de la sesión (sin mostrarlo en la interfaz)
    const sesion = this.authService.obtenerSesion();
    const usuarioId = Number(sesion?.id_usuario);

    if (!usuarioId) {
      this.mostrarAlerta('Error de autenticación: No se encontró la sesión del usuario.', 'danger');
      return;
    }

    const payload: VentaRequest = {
      usuarioId: usuarioId,
      detalles: this.productosVenta().map((item) => ({
        idProducto: item.idProducto,
        cantidad: item.cantidad,
        precio: item.precio,
      })),
    };

    this.guardando.set(true);

    this.serviceVentas.registrarVenta(payload).subscribe({
      next: (ventaCreada) => {
        this.guardando.set(false);
        this.mostrarAlerta(
          `Venta #${ventaCreada.id} registrada exitosamente. Total: $${ventaCreada.total.toFixed(2)}`,
          'success',
        );
        this.productosVenta.set([]);
        this.cargarProductos(); // Actualizar stock de productos
        this.cargarHistorialVentas(); // Refrescar historial
      },
      error: (err) => {
        this.guardando.set(false);
        this.mostrarAlerta(
          mensajeDeError(err, 'No se pudo guardar la venta en el servidor.'),
          'danger',
        );
      },
    });
  }

  // Historial de ventas
  cargarHistorialVentas(): void {
    this.cargandoVentas.set(true);
    this.errorVentas.set('');
    this.serviceVentas.getVentas().subscribe({
      next: (data) => {
        this.ventas.set(data || []);
        this.cargandoVentas.set(false);
      },
      error: (err) => {
        this.ventas.set([]);
        this.errorVentas.set(mensajeDeError(err, 'No se pudo cargar el historial de ventas.'));
        this.cargandoVentas.set(false);
      },
    });
  }

  verDetalleModal(v: Venta): void {
    this.ventaDetalleModal.set(v);
  }

  cerrarModal(): void {
    this.ventaDetalleModal.set(null);
  }

  mostrarAlerta(texto: string, tipo: 'success' | 'danger' | 'warning'): void {
    if (tipo === 'success') {
      this.alertService.success(texto);
    } else if (tipo === 'danger') {
      this.alertService.error(texto);
    } else {
      this.alertService.warning(texto);
    }
  }
}

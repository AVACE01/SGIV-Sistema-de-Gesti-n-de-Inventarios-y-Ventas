import { Component, OnInit, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Producto } from '../../modelo/productos';
import { Service } from '../../Service/service';
import { Router, RouterOutlet } from '@angular/router';

@Component({
  selector: 'app-listar',
  imports: [CommonModule, RouterOutlet],
  standalone: true,
  templateUrl: './listar.html',
  styleUrl: './listar.css',
})
export class Listar implements OnInit {
  Productos2: Producto[] = [];

  constructor(
    private service: Service,
    private router: Router,
    private cdr: ChangeDetectorRef,
  ) {}

  ngOnInit() {
    this.cargarTiposProductos();
    
  }

  cargarTiposProductos() {
    this.service.getProducto().subscribe((data) => {
      this.Productos2 = data;
      this.cdr.detectChanges();
    });
  }

  Editar(producto: Producto): void {
    localStorage.setItem('idProducto', producto.idProducto.toString());
    this.router.navigate(['edit']);
  }

  Detele(producto: Producto) {
    const confirmacion = window.confirm(`¿Eliminar "${producto.nombre}"?`);
    if (!confirmacion) return;

    this.service.deleteProducto(producto).subscribe({
      next: () => {
        this.cargarTiposProductos();
        alert('Producto eliminado');
      },
      error: (err) => {
        console.error('Error al eliminar:', err);
        alert('No se pudo eliminar el producto');
      },
    });
  }

  Listar() {
    this.router.navigate(['listar']);
  }
  
  Nuevo() {
   
    this.router.navigate(['add']);
  }

  
}

import { ChangeDetectorRef, Component, OnInit } from '@angular/core';
import { Producto } from '../../modelo/productos';
import { Service } from '../../Service/service'; // ← Importa el servicio
import { Router } from '@angular/router'; // ← Importa el router
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Tipos } from '../../modelo/tipos';
import { ServiceTipos } from '../../Service/service-tipos';

@Component({
  selector: 'app-add',
  standalone: true,
  imports: [CommonModule, FormsModule], // ← Agrega CommonModule si usas ngIf, ngFor, etc.
  templateUrl: './add.html',
  styleUrl: './add.css',
})
export class Add implements OnInit {
  producto: Producto = {
    idProducto: 0,
    nombre: '',
    cantidad: 0,
    idTipo: null,
  };

  tipoIdSeleccionado: number | null = null;

  tipos: Tipos[] = [];

  constructor(
    private service: Service,
    private serviceTipos: ServiceTipos,
    private router: Router,
    private cdr: ChangeDetectorRef,
  ) {}

  ngOnInit() {
    this.serviceTipos.getTipos().subscribe((data) => {
      this.tipos = data;
      this.cdr.detectChanges();
    });
  }

 
  Guardar() {  
    if (!this.producto.nombre || !this.producto.cantidad || !this.producto.idTipo) {
      alert('Complete todos los campos');
      return;
    }
    this.service.createProducto(this.producto).subscribe({
      next: () => {
        alert('Se agregó con éxito');
        this.Listar();
      },
      error: (err) => console.error('Error al guardar:', err)
    });
  }


    Listar() {
    this.router.navigate(['listar']);
  }
}

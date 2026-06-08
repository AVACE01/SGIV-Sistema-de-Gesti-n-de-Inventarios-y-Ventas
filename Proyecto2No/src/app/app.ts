import { Component, signal } from '@angular/core';
import { Router, RouterOutlet } from '@angular/router';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  protected readonly title = signal('Proyecto2No');

  constructor(private router: Router) {}

  ListarTipos() {
    this.router.navigate(['/tipos/listar']);
  }

  Listar() {
    this.router.navigate(['listar']);
  }
}

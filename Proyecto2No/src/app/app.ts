import { ChangeDetectionStrategy, Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { AlertHostComponent } from './shared/alert-host/alert-host.component';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, AlertHostComponent],
  templateUrl: './app.html',
  styleUrl: './app.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class App {}

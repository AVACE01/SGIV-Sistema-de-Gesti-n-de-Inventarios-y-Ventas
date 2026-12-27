import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { Usuario } from '../modelo/usuario';
import { mensajeDeError } from '../interceptors/error.interceptor';
import { AuthService } from '../Service/auth.service';

type ModoAuth = 'login' | 'registro' | 'recuperar';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [FormsModule],
  templateUrl: './login.html',
  styleUrls: ['./login.css'],
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class LoginComponent {
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);

  // Modo de pantalla: 'login' | 'registro' | 'recuperar'
  readonly modo = signal<ModoAuth>('login');

  // Campos Login
  readonly username = signal('');
  readonly password = signal('');

  // Campos Registro
  readonly regNombre = signal('');
  readonly regUsername = signal('');
  readonly regCorreo = signal('');
  readonly regTelefono = signal('');
  readonly regPassword = signal('');
  readonly regConfirmarPassword = signal('');

  // Campos Recuperación (Flujo 2 pasos)
  readonly contacto = signal('');
  readonly codigo = signal('');
  readonly codigoEnviado = signal(false);
  readonly codigoValidado = signal(false);
  readonly nuevaPassword = signal('');
  readonly confirmarPassword = signal('');

  // Estados UI
  readonly loading = signal(false);

  get cargando(): boolean {
    return this.loading();
  }

  set cargando(val: boolean) {
    this.loading.set(val);
  }

  readonly errorMensaje = signal('');
  readonly exitoMensaje = signal('');

  cambiarModo(nuevoModo: ModoAuth): void {
    this.modo.set(nuevoModo);
    this.errorMensaje.set('');
    this.exitoMensaje.set('');
    this.resetRecuperacion();
  }

  resetRecuperacion(): void {
    this.contacto.set('');
    this.codigo.set('');
    this.codigoEnviado.set(false);
    this.codigoValidado.set(false);
    this.nuevaPassword.set('');
    this.confirmarPassword.set('');
    this.loading.set(false);
  }

  onLogin(): void {
    if (!this.username() || !this.password()) {
      this.errorMensaje.set('Por favor ingresa usuario y contraseña.');
      return;
    }

    this.loading.set(true);
    this.errorMensaje.set('');
    this.exitoMensaje.set('');

    this.authService.login({ username: this.username(), password: this.password() }).subscribe({
      next: (res) => {
        this.loading.set(false);
        this.authService.guardarSesion(res);
        if (this.authService.puedeVerProductos()) {
          this.router.navigate(['/listar']);
        } else {
          this.router.navigate(['/ventas']);
        }
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMensaje.set(
          mensajeDeError(err, 'Error al iniciar sesión. Verifica tus credenciales.'),
        );
      },
    });
  }

  onRegistro(): void {
    if (
      !this.regUsername() ||
      !this.regPassword() ||
      !this.regNombre() ||
      !this.regCorreo() ||
      !this.regTelefono()
    ) {
      this.errorMensaje.set('Por favor completa todos los campos para registrarte.');
      return;
    }

    if (this.regPassword() !== this.regConfirmarPassword()) {
      this.errorMensaje.set('Las contraseñas no coinciden.');
      return;
    }

    this.loading.set(true);
    this.errorMensaje.set('');
    this.exitoMensaje.set('');

    const nuevoUsuario: Usuario = {
      username: this.regUsername().trim(),
      password: this.regPassword().trim(),
      nombre: this.regNombre().trim(),
      correo: this.regCorreo().trim(),
      telefono: this.regTelefono().trim(),
    };

    this.authService.register(nuevoUsuario).subscribe({
      next: () => {
        this.loading.set(false);
        this.exitoMensaje.set('¡Registro exitoso! Ya puedes iniciar sesión con tu cuenta.');
        this.username.set(this.regUsername());
        this.password.set('');
        this.regNombre.set('');
        this.regUsername.set('');
        this.regCorreo.set('');
        this.regTelefono.set('');
        this.regPassword.set('');
        this.regConfirmarPassword.set('');
        setTimeout(() => {
          this.modo.set('login');
        }, 1800);
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMensaje.set(
          mensajeDeError(
            err,
            'Error al registrar usuario. Es posible que el nombre de usuario o correo ya existan.',
          ),
        );
      },
    });
  }

  // Paso 1: Enviar código a correo o WhatsApp
  onEnviarCodigo(): void {
    if (!this.contacto() || !this.contacto().trim()) {
      this.errorMensaje.set('Por favor ingresa tu correo electrónico o número de teléfono.');
      return;
    }

    this.loading.set(true);
    this.errorMensaje.set('');
    this.exitoMensaje.set('');

    this.authService.solicitarCodigo(this.contacto().trim()).subscribe({
      next: (res) => {
        this.loading.set(false);
        this.codigoEnviado.set(true);
        this.exitoMensaje.set(
          res?.mensaje || 'Código de verificación enviado. Revisa tu bandeja de correo o WhatsApp.',
        );
      },
      error: (err) => {
        this.loading.set(false);
        if (err.status === 404) {
          this.errorMensaje.set('El correo/celular ingresado no está registrado');
        } else {
          this.errorMensaje.set(
            mensajeDeError(
              err,
              'Error al solicitar código. Verifica que el servidor backend esté encendido.',
            ),
          );
        }
      },
    });
  }

  // Paso 1.5: Validar código ingresado
  onValidarCodigo(): void {
    if (!this.codigo() || !this.codigo().trim()) {
      this.errorMensaje.set('Por favor ingresa el código de 6 dígitos.');
      return;
    }

    this.loading.set(true);
    this.errorMensaje.set('');
    this.exitoMensaje.set('');

    this.authService.validarCodigo(this.contacto().trim(), this.codigo().trim()).subscribe({
      next: () => {
        this.loading.set(false);
        this.codigoValidado.set(true);
        this.exitoMensaje.set(
          'Código validado correctamente. Ahora puedes definir tu nueva contraseña.',
        );
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMensaje.set(
          mensajeDeError(err, 'El código ingresado es incorrecto o ha expirado.'),
        );
      },
    });
  }

  // Paso 2: Restablecer contraseña y volver al Login
  onRestablecerPassword(): void {
    if (!this.nuevaPassword() || !this.confirmarPassword()) {
      this.errorMensaje.set('Por favor completa todos los campos de contraseña.');
      return;
    }

    if (this.nuevaPassword() !== this.confirmarPassword()) {
      this.errorMensaje.set('Las contraseñas no coinciden.');
      return;
    }

    this.loading.set(true);
    this.errorMensaje.set('');
    this.exitoMensaje.set('');

    this.authService
      .restablecerPassword(
        this.contacto().trim(),
        this.codigo().trim(),
        this.nuevaPassword().trim(),
      )
      .subscribe({
        next: (res) => {
          this.loading.set(false);
          this.exitoMensaje.set(
            res?.mensaje || 'Contraseña actualizada con éxito. Redirigiendo al login...',
          );
          this.resetRecuperacion();
          setTimeout(() => {
            this.modo.set('login');
            this.router.navigate(['/login']);
          }, 1500);
        },
        error: (err) => {
          this.loading.set(false);
          this.errorMensaje.set(
            mensajeDeError(err, 'No se pudo actualizar la contraseña. Intenta de nuevo.'),
          );
        },
      });
  }
}

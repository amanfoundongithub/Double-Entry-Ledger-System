import { Component, inject } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { NotificationService } from './core/services/notification.service';
import { ThemeService } from './core/services/theme.service';
import { IconComponent } from './shared/ui/icon.component';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, IconComponent],
  templateUrl: './app.html',
})
export class App {
  protected readonly notifications = inject(NotificationService);

  constructor() {
    // Instantiating the service applies the saved theme before the first view renders.
    inject(ThemeService);
  }
}

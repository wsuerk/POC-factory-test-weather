import { Component, inject, signal } from '@angular/core';
import { GreetingService } from './greeting.service';

/** The example feature's page: type a name and see the API's greeting. */
@Component({
  selector: 'app-greeting-page',
  templateUrl: './greeting-page.html',
})
export class GreetingPage {
  private readonly greetings = inject(GreetingService);
  protected readonly message = signal<string | null>(null);

  greet(name: string): void {
    this.greetings.greet(name).subscribe((greeting) => this.message.set(greeting.message));
  }
}

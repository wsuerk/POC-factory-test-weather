import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';

/** The shell: page layout and the router outlet only. Features live under `features/`. */
@Component({
  imports: [RouterOutlet],
  selector: 'app-root',
  styleUrl: './app.css',
  templateUrl: './app.html',
})
export class App {}

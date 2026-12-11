import { Component, input, output } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MatIcon } from '@angular/material/icon';

@Component({
  imports: [MatButton,
    MatIcon],
  selector: 'app-delete-button',
  styleUrl: './delete-button.component.scss',
  templateUrl: './delete-button.component.html'
})
export class DeleteButtonComponent {
  disabled = input<boolean>(false);

  deleteClicked = output<void>();

  text = input<string>();
}

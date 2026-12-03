import { Routes } from '@angular/router';
import { WorkbenchComponent } from './features/workbench/workbench.component';

export const routes: Routes = [
  { path: '', component: WorkbenchComponent },
  { path: '**', redirectTo: '' },
];
import { Routes } from '@angular/router';
import { V2WorkbenchComponent } from './features/v2-workbench/v2-workbench.component';

export const routes: Routes = [
  { path: '', component: V2WorkbenchComponent },
  { path: '**', redirectTo: '' },
];
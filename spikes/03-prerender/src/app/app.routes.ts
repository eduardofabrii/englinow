import { Routes } from '@angular/router';
import { Home, NewsPage } from './pages';

export const routes: Routes = [
  { path: '', component: Home },
  { path: 'news/:slug', component: NewsPage },
];

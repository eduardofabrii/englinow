import { Routes } from '@angular/router';
import { About, Home, NewsPage } from './pages';

export const routes: Routes = [
  { path: '', component: Home, title: 'englinow · English, every day.' },
  { path: 'news/:slug', component: NewsPage },
  { path: 'sobre', component: About, title: 'Sobre · englinow' },
];

import {Component, OnInit} from '@angular/core';
import {NavigationComponent} from "../../components/navigation/navigation.component";
import {DatePipe, NgForOf, NgIf} from "@angular/common";
import {RatingComponent} from "../../components/rating/rating.component";
import {PageResponseBorrowedBooksResponse} from "../../../../services/models/page-response-borrowed-books-response";
import {BookService} from "../../../../services/services/book.service";

@Component({
  selector: 'app-lent-out-books',
  standalone: true,
  imports: [
    NavigationComponent,
    NgForOf,
    DatePipe,
    NgIf,
    RatingComponent
  ],
  templateUrl: './lent-out-books.component.html',
  styleUrl: './lent-out-books.component.scss'
})
export class LentOutBooksComponent implements OnInit {
  lentOutBooks: PageResponseBorrowedBooksResponse = {}
  page = 0
  size = 10

  constructor(
    private bookService: BookService,
  ) {
  }

  ngOnInit(): void {
    this.findLentOutBooks()
  }

  goToPage(page: number) {
    this.page = page
    this.findLentOutBooks()
  }

  private findLentOutBooks() {
    this.bookService.findAllLentOutBooks({
      page: this.page,
      size: this.size
    }).subscribe({
      next: (resp) => {
        this.lentOutBooks = resp
      }
    })
  }
}
